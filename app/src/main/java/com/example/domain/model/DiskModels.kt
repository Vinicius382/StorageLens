package com.example.domain.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

enum class FileCategory(@param:StringRes val labelRes: Int) {
    IMAGES(R.string.category_images),
    VIDEOS(R.string.category_videos),
    AUDIO(R.string.category_audio),
    DOCUMENTS(R.string.category_documents),
    APKS(R.string.category_apks),
    ARCHIVES(R.string.category_archives),
    OTHER(R.string.category_other);

    companion object {
        private val imageExtensions = setOf(
            "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif",
            "svg", "raw", "dng", "cr2", "nef", "tif", "tiff", "avif", "ico"
        )
        private val videoExtensions = setOf(
            "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "3gp",
            "m4v", "mpeg", "mpg", "ts", "mts", "vob"
        )
        private val audioExtensions = setOf(
            "mp3", "wav", "flac", "aac", "ogg", "oga", "m4a", "wma",
            "opus", "amr", "mid", "midi", "aiff", "alac"
        )
        private val documentExtensions = setOf(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            "rtf", "odt", "ods", "odp", "csv", "md", "epub", "mobi",
            "json", "xml", "html", "htm", "log", "yaml", "yml"
        )
        private val apkExtensions = setOf(
            "apk", "apks", "apkm", "xapk", "aab"
        )
        private val archiveExtensions = setOf(
            "zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz",
            "zst", "iso", "cab", "lz", "lz4"
        )

        fun fromExtension(extension: String): FileCategory {
            val normalized = extension.lowercase()
            return when {
                normalized in imageExtensions -> IMAGES
                normalized in videoExtensions -> VIDEOS
                normalized in audioExtensions -> AUDIO
                normalized in documentExtensions -> DOCUMENTS
                normalized in apkExtensions -> APKS
                normalized in archiveExtensions -> ARCHIVES
                else -> OTHER
            }
        }
    }
}

@Immutable
data class VolumeStorageInfo(
    val rootPath: String,
    val totalBytes: Long,
    val usedBytes: Long,
    val freeBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class FileEntry(
    val name: String,
    val fullPath: String,
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val extension: String,
    val category: FileCategory
)

@Immutable
data class FolderNode(
    val name: String,
    val fullPath: String,
    val relativePath: String,
    val totalSizeBytes: Long,
    val directFileCount: Int,
    val totalFileCount: Int,
    val totalSubfolderCount: Int,
    val lastModifiedMillis: Long,
    val childrenFolders: List<FolderNode>,
    val childrenFiles: List<FileEntry>,
    val isEmpty: Boolean
)

@Immutable
data class CategorySummary(
    val category: FileCategory,
    val totalBytes: Long,
    val fileCount: Int,
    val files: List<FileEntry>
)

@Immutable
data class DuplicateGroup(
    val sha256: String,
    val fileSizeBytes: Long,
    val files: List<FileEntry>
) {
    val wastedBytes: Long
        get() = (files.size - 1).coerceAtLeast(0).toLong() * fileSizeBytes
}

@Immutable
data class AppStorageEntry(
    val appName: String,
    val packageName: String,
    val appBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long
) {
    val totalBytes: Long
        get() = appBytes + dataBytes + cacheBytes
}

enum class ScanPhase {
    SCANNING_FILES,
    HASHING_PARTIAL,
    HASHING_FULL
}

@Immutable
data class ScanProgress(
    val phase: ScanPhase = ScanPhase.SCANNING_FILES,
    val currentFolderPath: String = "",
    val filesAnalyzed: Int = 0,
    val bytesAccumulated: Long = 0L,
    val candidatesProcessed: Int = 0,
    val candidatesTotal: Int = 0
)

@Immutable
data class ExtensionSummary(
    val extensionKey: String,
    val displayLabel: String,
    val totalBytes: Long,
    val fileCount: Int
)

@Immutable
data class DiskScanResult(
    val volumeInfo: VolumeStorageInfo,
    val rootFolder: FolderNode,
    val allFolders: List<FolderNode>,
    val allFiles: List<FileEntry>,
    val categories: List<CategorySummary>,
    val largestFilesSorted: List<FileEntry>,
    val duplicateGroups: List<DuplicateGroup>,
    val totalDuplicateRecoverableBytes: Long,
    val emptyFolders: List<FolderNode>,
    val zeroByteFiles: List<FileEntry>,
    val scanDurationMillis: Long,
    val skippedRestrictedDirsCount: Int
) {
    /**
     * Diferença entre o espaço ocupado informado pelo StatFs e o total varrido acessível.
     * Representa sistema Android, partições protegidas e pastas restritas (/Android/data, /Android/obb).
     */
    val systemRestrictedBytes: Long
        get() = (volumeInfo.usedBytes - rootFolder.totalSizeBytes).coerceAtLeast(0L)
}

fun isHiddenName(name: String): Boolean = name.startsWith(".")

fun isHiddenPath(relativePath: String, name: String): Boolean {
    if (name.startsWith(".")) return true
    if (relativePath.isBlank()) return false
    return relativePath.split('/').any { it.startsWith(".") }
}

@Immutable
sealed interface InspectableItem {
    val name: String
    val fullPath: String
    val sizeBytes: Long
    val lastModifiedMillis: Long

    @Immutable
    data class FileItem(val entry: FileEntry) : InspectableItem {
        override val name: String get() = entry.name
        override val fullPath: String get() = entry.fullPath
        override val sizeBytes: Long get() = entry.sizeBytes
        override val lastModifiedMillis: Long get() = entry.lastModifiedMillis
    }

    @Immutable
    data class FolderItem(val node: FolderNode) : InspectableItem {
        override val name: String get() = node.name
        override val fullPath: String get() = node.fullPath
        override val sizeBytes: Long get() = node.totalSizeBytes
        override val lastModifiedMillis: Long get() = node.lastModifiedMillis
    }
}
