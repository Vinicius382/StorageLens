package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.media.RamThumbnailCache
import com.example.domain.model.FileCategory
import com.example.domain.model.FileEntry

private val bitmapSupportedExtensions = setOf(
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif"
)

@Composable
fun RamImageThumbnail(
    entry: FileEntry,
    thumbnailCache: RamThumbnailCache,
    modifier: Modifier = Modifier,
    fallbackIconSize: Dp = 28.dp
) {
    val catColor = categoryColor(entry.category)
    val canDecodeBitmap = entry.category == FileCategory.IMAGES &&
        entry.sizeBytes > 0L &&
        entry.extension.lowercase() in bitmapSupportedExtensions

    val bitmap: Bitmap? by produceState(
        initialValue = if (canDecodeBitmap) thumbnailCache.getCached(entry.fullPath) else null,
        key1 = entry.fullPath,
        key2 = canDecodeBitmap
    ) {
        if (canDecodeBitmap && value == null) {
            value = thumbnailCache.loadThumbnail(entry.fullPath)
        }
    }

    Box(
        modifier = modifier.background(catColor.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        val loadedBitmap = bitmap
        if (loadedBitmap != null && !loadedBitmap.isRecycled) {
            Image(
                bitmap = loadedBitmap.asImageBitmap(),
                contentDescription = entry.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = categoryIcon(entry.category),
                contentDescription = androidx.compose.ui.res.stringResource(entry.category.labelRes),
                tint = catColor,
                modifier = Modifier.size(fallbackIconSize)
            )
        }
    }
}
