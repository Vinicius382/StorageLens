package com.example.data.scanner

import com.example.domain.model.DuplicateGroup
import com.example.domain.model.FileEntry
import com.example.domain.model.ScanPhase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.Paths
import java.security.MessageDigest

/**
 * Detector de arquivos duplicados 100% somente leitura em 3 etapas:
 * 1) Agrupamento por tamanho idêntico (> 0 bytes).
 * 2) Hash parcial rápido (primeiros 8 KB + últimos 8 KB).
 * 3) Hash SHA-256 completo apenas para empates no hash parcial.
 */
class DuplicateDetector {

    companion object {
        private const val PARTIAL_CHUNK_SIZE = 8 * 1024 // 8 KB
        private const val FULL_BUFFER_SIZE = 64 * 1024 // 64 KB
    }

    suspend fun findDuplicates(
        allFiles: List<FileEntry>,
        onProgress: (phase: ScanPhase, currentPath: String, processed: Int, total: Int) -> Unit
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()

        // Etapa 1: Agrupar apenas arquivos com tamanho idêntico (> 0 bytes)
        val sameSizeGroups = allFiles
            .asSequence()
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .values
            .filter { it.size >= 2 }

        val partialCandidates = sameSizeGroups.flatten()
        if (partialCandidates.isEmpty()) {
            return@withContext emptyList()
        }

        // Etapa 2: Hash parcial (primeiros 8 KB + últimos 8 KB)
        val partialGroups = HashMap<String, MutableList<FileEntry>>()
        var processedPartial = 0
        val totalPartial = partialCandidates.size
        var lastReportTime = 0L

        for (entry in partialCandidates) {
            currentCoroutineContext().ensureActive()
            val now = System.currentTimeMillis()
            if (processedPartial == 0 || now - lastReportTime >= 80L || processedPartial == totalPartial - 1) {
                onProgress(
                    ScanPhase.HASHING_PARTIAL,
                    entry.relativePath.ifEmpty { entry.name },
                    processedPartial,
                    totalPartial
                )
                lastReportTime = now
            }

            val partialHash = computePartialHashReadOnly(entry)
            if (partialHash != null) {
                val key = "${entry.sizeBytes}:$partialHash"
                partialGroups.getOrPut(key) { mutableListOf() }.add(entry)
            }
            processedPartial++
        }

        val fullHashCandidates = partialGroups.values.filter { it.size >= 2 }.flatten()
        if (fullHashCandidates.isEmpty()) {
            return@withContext emptyList()
        }

        // Etapa 3: SHA-256 completo apenas para os empates do hash parcial
        val fullGroups = HashMap<String, MutableList<FileEntry>>()
        var processedFull = 0
        val totalFull = fullHashCandidates.size
        lastReportTime = 0L

        for (entry in fullHashCandidates) {
            currentCoroutineContext().ensureActive()
            val now = System.currentTimeMillis()
            if (processedFull == 0 || now - lastReportTime >= 80L || processedFull == totalFull - 1) {
                onProgress(
                    ScanPhase.HASHING_FULL,
                    entry.relativePath.ifEmpty { entry.name },
                    processedFull,
                    totalFull
                )
                lastReportTime = now
            }

            val fullHash = computeFullSha256ReadOnly(entry)
            if (fullHash != null) {
                val key = "${entry.sizeBytes}:$fullHash"
                fullGroups.getOrPut(key) { mutableListOf() }.add(entry)
            }
            processedFull++
        }

        onProgress(ScanPhase.HASHING_FULL, "", totalFull, totalFull)

        fullGroups.entries
            .asSequence()
            .filter { it.value.size >= 2 }
            .map { (compositeKey, entries) ->
                val sha = compositeKey.substringAfter(':')
                val sortedCopies = entries.sortedBy { it.fullPath }
                DuplicateGroup(
                    sha256 = sha,
                    fileSizeBytes = sortedCopies.first().sizeBytes,
                    files = sortedCopies
                )
            }
            .sortedByDescending { it.wastedBytes }
            .toList()
    }

    private fun computePartialHashReadOnly(entry: FileEntry): String? {
        return try {
            val path = Paths.get(entry.fullPath)
            if (Files.isSymbolicLink(path)) return null
            val file = File(entry.fullPath)
            if (!file.isFile || !file.canRead()) return null

            val digest = MessageDigest.getInstance("SHA-256")
            RandomAccessFile(file, "r").use { raf ->
                val length = raf.length()
                if (length <= 0L) return null

                if (length <= PARTIAL_CHUNK_SIZE * 2L) {
                    val buffer = ByteArray(length.toInt())
                    raf.readFully(buffer)
                    digest.update(buffer)
                } else {
                    val head = ByteArray(PARTIAL_CHUNK_SIZE)
                    raf.seek(0L)
                    raf.readFully(head)
                    digest.update(head)

                    val tail = ByteArray(PARTIAL_CHUNK_SIZE)
                    raf.seek(length - PARTIAL_CHUNK_SIZE)
                    raf.readFully(tail)
                    digest.update(tail)
                }
            }
            digest.digest().toHexString()
        } catch (_: SecurityException) {
            null
        } catch (_: AccessDeniedException) {
            null
        } catch (_: IOException) {
            null
        }
    }

    private suspend fun computeFullSha256ReadOnly(entry: FileEntry): String? {
        return try {
            val path = Paths.get(entry.fullPath)
            if (Files.isSymbolicLink(path)) return null
            val file = File(entry.fullPath)
            if (!file.isFile || !file.canRead()) return null

            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(FULL_BUFFER_SIZE)
            FileInputStream(file).use { input ->
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val bytesRead = input.read(buffer)
                    if (bytesRead <= 0) break
                    digest.update(buffer, 0, bytesRead)
                }
            }
            digest.digest().toHexString()
        } catch (_: SecurityException) {
            null
        } catch (_: AccessDeniedException) {
            null
        } catch (_: IOException) {
            null
        }
    }

    private fun ByteArray.toHexString(): String {
        val chars = CharArray(size * 2)
        val hexDigits = "0123456789abcdef"
        for (i in indices) {
            val v = this[i].toInt() and 0xFF
            chars[i * 2] = hexDigits[v ushr 4]
            chars[i * 2 + 1] = hexDigits[v and 0x0F]
        }
        return String(chars)
    }
}
