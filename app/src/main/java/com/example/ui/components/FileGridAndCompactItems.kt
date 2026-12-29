package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.RamThumbnailCache
import com.example.domain.model.FileEntry
import com.example.domain.model.FolderNode
import com.example.domain.util.Formatters
import com.example.domain.util.formatFolderCountsLocalized
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.viewmodel.SortOption

fun sortFoldersBy(folders: List<FolderNode>, sortOption: SortOption): List<FolderNode> {
    return when (sortOption) {
        SortOption.SIZE_DESC -> folders.sortedByDescending { it.totalSizeBytes }
        SortOption.SIZE_ASC -> folders.sortedBy { it.totalSizeBytes }
        SortOption.NAME_ASC -> folders.sortedBy { it.name.lowercase() }
        SortOption.DATE_DESC -> folders.sortedByDescending { it.lastModifiedMillis }
        SortOption.FILE_COUNT_DESC -> folders.sortedWith(
            compareByDescending<FolderNode> { it.totalFileCount }
                .thenByDescending { it.totalSizeBytes }
        )
    }
}

fun sortFilesBy(files: List<FileEntry>, sortOption: SortOption): List<FileEntry> {
    return when (sortOption) {
        SortOption.SIZE_DESC, SortOption.FILE_COUNT_DESC -> files.sortedByDescending { it.sizeBytes }
        SortOption.SIZE_ASC -> files.sortedBy { it.sizeBytes }
        SortOption.NAME_ASC -> files.sortedBy { it.name.lowercase() }
        SortOption.DATE_DESC -> files.sortedByDescending { it.lastModifiedMillis }
    }
}

@Composable
fun CompactFolderRow(
    folder: FolderNode,
    parentTotalBytes: Long,
    onOpenFolder: () -> Unit,
    onInspectFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCategoryPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onOpenFolder)
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Outlined.Folder,
            contentDescription = folder.name,
            tint = palette.folderBar,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = folder.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${Formatters.formatBytes(folder.totalSizeBytes)} · ${Formatters.formatPercent(folder.totalSizeBytes, parentTotalBytes)}",
            style = MonoMetricSmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        IconButton(onClick = onInspectFolder) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = stringResource(R.string.action_details),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun CompactFileRow(
    entry: FileEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = categoryColor(entry.category)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = categoryIcon(entry.category),
            contentDescription = stringResource(entry.category.labelRes),
            tint = catColor,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = entry.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = Formatters.formatBytes(entry.sizeBytes),
            style = MonoMetricSmallStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun FolderGridCard(
    folder: FolderNode,
    parentTotalBytes: Long,
    onOpenFolder: () -> Unit,
    onInspectFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalCategoryPalette.current
    val fraction = if (parentTotalBytes > 0L) {
        (folder.totalSizeBytes.toFloat() / parentTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    NeutralCard(
        onClick = onOpenFolder,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.folderBar.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = folder.name,
                        tint = palette.folderBar,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onInspectFolder) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = stringResource(R.string.action_details),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = folder.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = formatFolderCountsLocalized(folder.totalSubfolderCount, folder.totalFileCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = Formatters.formatBytes(folder.totalSizeBytes),
                    style = MonoMetricMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = Formatters.formatPercent(folder.totalSizeBytes, parentTotalBytes),
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }

            ProportionBar(
                fraction = fraction,
                color = palette.folderBar,
                height = 4.dp
            )
        }
    }
}

@Composable
fun FileGridCard(
    entry: FileEntry,
    referenceBytes: Long?,
    thumbnailCache: RamThumbnailCache,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = categoryColor(entry.category)
    val fraction = if (referenceBytes != null && referenceBytes > 0L) {
        (entry.sizeBytes.toFloat() / referenceBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    NeutralCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            RamImageThumbnail(
                entry = entry,
                thumbnailCache = thumbnailCache,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            )
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatBytes(entry.sizeBytes),
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
                if (referenceBytes != null && referenceBytes > 0L) {
                    Spacer(modifier = Modifier.height(2.dp))
                    ProportionBar(
                        fraction = fraction,
                        color = catColor,
                        height = 4.dp
                    )
                }
            }
        }
    }
}
