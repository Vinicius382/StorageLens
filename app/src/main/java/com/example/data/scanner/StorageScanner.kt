package com.example.data.scanner

import android.os.Environment
import android.os.StatFs
import com.example.domain.model.CategorySummary
import com.example.domain.model.DiskScanResult
import com.example.domain.model.FileCategory
import com.example.domain.model.FileEntry
import com.example.domain.model.FolderNode
import com.example.domain.model.ScanPhase
import com.example.domain.model.ScanProgress
import com.example.domain.model.VolumeStorageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.attribute.BasicFileAttributes

/**
 * Varredor de armazenamento 100% somente leitura e exclusivamente em memória RAM.
 * Ignora obrigatoriamente links simbólicos e trata pastas restritas do sistema de forma silenciosa.
 */
class StorageScanner(
    private val duplicateDetector: DuplicateDetector = DuplicateDetector()
) {

    fun readVolumeStorageInfo(): VolumeStorageInfo {
        val rootDir = Environment.getExternalStorageDirectory()
        val rootPath = rootDir.absolutePath
        return try {
            val statFs = StatFs(rootPath)
            val total = statFs.totalBytes
            val free = statFs.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            VolumeStorageInfo(
                rootPath = rootPath,
                totalBytes = total,
                usedBytes = used,
                freeBytes = free
            )
        } catch (_: Exception) {
            VolumeStorageInfo(
                rootPath = rootPath,
                totalBytes = 0L,
                usedBytes = 0L,
                freeBytes = 0L
            )
        }
    }

    suspend fun scanPrimaryStorage(
        onProgress: (ScanProgress) -> Unit
    ): DiskScanResult = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val rootDir = Environment.getExternalStorageDirectory()
        val rootPath = rootDir.toPath()
        val rootPathString = rootDir.absolutePath
        val volumeInfo = readVolumeStorageInfo()

        val allFiles = ArrayList<FileEntry>(2048)
        val allFolders = ArrayList<FolderNode>(512)
        val emptyFolders = ArrayList<FolderNode>(64)
        val zeroByteFiles = ArrayList<FileEntry>(64)

        var filesAnalyzed = 0
        var bytesAccumulated = 0L
        var skippedRestrictedDirs = 0
        var lastEmitTime = 0L

        suspend fun emitFileProgress(currentPath: String, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (force || now - lastEmitTime >= 80L) {
                lastEmitTime = now
                onProgress(
                    ScanProgress(
                        phase = ScanPhase.SCANNING_FILES,
                        currentFolderPath = currentPath,
                        filesAnalyzed = filesAnalyzed,
                        bytesAccumulated = bytesAccumulated
                    )
                )
            }
        }

        fun toRelativePath(absolutePath: String): String {
            return when {
                absolutePath == rootPathString -> ""
                absolutePath.startsWith("$rootPathString/") -> absolutePath.removePrefix("$rootPathString/")
                else -> absolutePath
            }
        }

        suspend fun walkDirectory(dirPath: Path, isRoot: Boolean): FolderNode? {
            currentCoroutineContext().ensureActive()

            // Regra obrigatória: ignorar links simbólicos para evitar loops infinitos e contagem duplicada
            if (Files.isSymbolicLink(dirPath)) return null

            val dirAttrs = try {
                Files.readAttributes(dirPath, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS)
            } catch (_: SecurityException) {
                skippedRestrictedDirs++
                return null
            } catch (_: AccessDeniedException) {
                skippedRestrictedDirs++
                return null
            } catch (_: IOException) {
                skippedRestrictedDirs++
                return null
            }

            if (!dirAttrs.isDirectory || dirAttrs.isSymbolicLink) return null

            val fullPath = dirPath.toString()
            val relativePath = toRelativePath(fullPath)
            val displayName = if (isRoot) "Armazenamento Interno" else (dirPath.fileName?.toString() ?: fullPath)

            emitFileProgress(if (relativePath.isEmpty()) rootPathString else "/$relativePath")

            val childFolders = mutableListOf<FolderNode>()
            val childFiles = mutableListOf<FileEntry>()
            var accessRestricted = false
            var sawAnySkippedChild = false

            try {
                Files.newDirectoryStream(dirPath).use { stream ->
                    for (entryPath in stream) {
                        currentCoroutineContext().ensureActive()

                        // Ignora qualquer symlink imediatamente
                        if (Files.isSymbolicLink(entryPath)) {
                            sawAnySkippedChild = true
                            continue
                        }

                        val entryAttrs = try {
                            Files.readAttributes(
                                entryPath,
                                BasicFileAttributes::class.java,
                                LinkOption.NOFOLLOW_LINKS
                            )
                        } catch (_: SecurityException) {
                            skippedRestrictedDirs++
                            sawAnySkippedChild = true
                            continue
                        } catch (_: AccessDeniedException) {
                            skippedRestrictedDirs++
                            sawAnySkippedChild = true
                            continue
                        } catch (_: IOException) {
                            sawAnySkippedChild = true
                            continue
                        }

                        if (entryAttrs.isSymbolicLink) {
                            sawAnySkippedChild = true
                            continue
                        }

                        if (entryAttrs.isDirectory) {
                            val subNode = walkDirectory(entryPath, isRoot = false)
                            if (subNode != null) {
                                childFolders.add(subNode)
                            } else {
                                sawAnySkippedChild = true
                            }
                        } else if (entryAttrs.isRegularFile) {
                            val entryFullPath = entryPath.toString()
                            val entryName = entryPath.fileName?.toString() ?: entryFullPath
                            val ext = extractExtension(entryName)
                            val size = entryAttrs.size().coerceAtLeast(0L)
                            val modified = entryAttrs.lastModifiedTime().toMillis()
                            val fileEntry = FileEntry(
                                name = entryName,
                                fullPath = entryFullPath,
                                relativePath = toRelativePath(entryFullPath),
                                sizeBytes = size,
                                lastModifiedMillis = modified,
                                extension = ext,
                                category = FileCategory.fromExtension(ext)
                            )

                            childFiles.add(fileEntry)
                            allFiles.add(fileEntry)
                            if (size == 0L) {
                                zeroByteFiles.add(fileEntry)
                            }

                            filesAnalyzed++
                            bytesAccumulated += size
                            if (filesAnalyzed % 48 == 0) {
                                emitFileProgress(if (relativePath.isEmpty()) rootPathString else "/$relativePath")
                            }
                        }
                    }
                }
            } catch (_: SecurityException) {
                accessRestricted = true
                skippedRestrictedDirs++
            } catch (_: AccessDeniedException) {
                accessRestricted = true
                skippedRestrictedDirs++
            } catch (_: IOException) {
                accessRestricted = true
                skippedRestrictedDirs++
            }

            val sortedChildFolders = childFolders.sortedByDescending { it.totalSizeBytes }
            val sortedChildFiles = childFiles.sortedByDescending { it.sizeBytes }

            val totalSize = sortedChildFolders.sumOf { it.totalSizeBytes } +
                sortedChildFiles.sumOf { it.sizeBytes }
            val totalFiles = sortedChildFiles.size + sortedChildFolders.sumOf { it.totalFileCount }
            val totalSubfolders = sortedChildFolders.size + sortedChildFolders.sumOf { it.totalSubfolderCount }

            val isTrulyEmpty = !isRoot &&
                !accessRestricted &&
                !sawAnySkippedChild &&
                sortedChildFolders.isEmpty() &&
                sortedChildFiles.isEmpty()

            val node = FolderNode(
                name = displayName,
                fullPath = fullPath,
                relativePath = relativePath,
                totalSizeBytes = totalSize,
                directFileCount = sortedChildFiles.size,
                totalFileCount = totalFiles,
                totalSubfolderCount = totalSubfolders,
                lastModifiedMillis = dirAttrs.lastModifiedTime().toMillis(),
                childrenFolders = sortedChildFolders,
                childrenFiles = sortedChildFiles,
                isEmpty = isTrulyEmpty
            )

            if (!isRoot) {
                allFolders.add(node)
            }
            if (isTrulyEmpty) {
                emptyFolders.add(node)
            }

            return node
        }

        val rootFolder = walkDirectory(rootPath, isRoot = true) ?: FolderNode(
            name = "Armazenamento Interno",
            fullPath = rootPathString,
            relativePath = "",
            totalSizeBytes = 0L,
            directFileCount = 0,
            totalFileCount = 0,
            totalSubfolderCount = 0,
            lastModifiedMillis = 0L,
            childrenFolders = emptyList(),
            childrenFiles = emptyList(),
            isEmpty = false
        )

        emitFileProgress(rootPathString, force = true)
        currentCoroutineContext().ensureActive()

        // Agrupamento por categorias ordenado por tamanho decrescente
        val groupedByCategory = allFiles.groupBy { it.category }
        val categorySummaries = FileCategory.entries.map { category ->
            val filesInCat = (groupedByCategory[category] ?: emptyList())
                .sortedByDescending { it.sizeBytes }
            CategorySummary(
                category = category,
                totalBytes = filesInCat.sumOf { it.sizeBytes },
                fileCount = filesInCat.size,
                files = filesInCat
            )
        }.sortedByDescending { it.totalBytes }

        // Maiores arquivos ordenados decrescentemente
        val largestSorted = allFiles.sortedByDescending { it.sizeBytes }

        // Detecção automática de arquivos duplicados em 3 etapas ao final da varredura principal
        val duplicateGroups = duplicateDetector.findDuplicates(allFiles) { phase, currentPath, processed, total ->
            onProgress(
                ScanProgress(
                    phase = phase,
                    currentFolderPath = currentPath,
                    filesAnalyzed = filesAnalyzed,
                    bytesAccumulated = bytesAccumulated,
                    candidatesProcessed = processed,
                    candidatesTotal = total
                )
            )
        }

        val recoverableBytes = duplicateGroups.sumOf { it.wastedBytes }

        DiskScanResult(
            volumeInfo = volumeInfo,
            rootFolder = rootFolder,
            allFolders = allFolders.sortedByDescending { it.totalSizeBytes },
            allFiles = allFiles.toList(),
            categories = categorySummaries,
            largestFilesSorted = largestSorted,
            duplicateGroups = duplicateGroups,
            totalDuplicateRecoverableBytes = recoverableBytes,
            emptyFolders = emptyFolders.sortedBy { it.relativePath.lowercase() },
            zeroByteFiles = zeroByteFiles.sortedBy { it.relativePath.lowercase() },
            scanDurationMillis = (System.currentTimeMillis() - startTime).coerceAtLeast(1L),
            skippedRestrictedDirsCount = skippedRestrictedDirs
        )
    }

    private fun extractExtension(fileName: String): String {
        val lastDot = fileName.lastIndexOf('.')
        if (lastDot <= 0 || lastDot == fileName.lastIndex) return ""
        return fileName.substring(lastDot + 1).lowercase()
    }
}
