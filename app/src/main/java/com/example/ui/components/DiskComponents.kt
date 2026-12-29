package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CategorySummary
import com.example.domain.model.FileCategory
import com.example.domain.model.FileEntry
import com.example.domain.model.ScanPhase
import com.example.domain.model.ScanProgress
import com.example.domain.util.Formatters
import com.example.domain.util.formatDateTimeLocalized
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle

@Composable
fun categoryColor(category: FileCategory): Color {
    val palette = LocalCategoryPalette.current
    return when (category) {
        FileCategory.IMAGES -> palette.images
        FileCategory.VIDEOS -> palette.videos
        FileCategory.AUDIO -> palette.audio
        FileCategory.DOCUMENTS -> palette.documents
        FileCategory.APKS -> palette.apks
        FileCategory.ARCHIVES -> palette.archives
        FileCategory.OTHER -> palette.other
    }
}

fun categoryIcon(category: FileCategory): ImageVector {
    return when (category) {
        FileCategory.IMAGES -> Icons.Outlined.Image
        FileCategory.VIDEOS -> Icons.Outlined.VideoFile
        FileCategory.AUDIO -> Icons.Outlined.AudioFile
        FileCategory.DOCUMENTS -> Icons.Outlined.Description
        FileCategory.APKS -> Icons.Outlined.Android
        FileCategory.ARCHIVES -> Icons.Outlined.FolderZip
        FileCategory.OTHER -> Icons.Outlined.InsertDriveFile
    }
}

data class BarSegment(
    val fraction: Float,
    val color: Color
)

@Composable
fun SegmentedStorageBar(
    segments: List<BarSegment>,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val trackColor = LocalCategoryPalette.current.barTrack
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
    ) {
        drawRoundRect(
            color = trackColor,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
        )

        val visibleSegments = segments.filter { it.fraction > 0.002f }
        if (visibleSegments.isEmpty()) return@Canvas

        val gapPx = 2.dp.toPx()
        val totalGaps = (visibleSegments.size - 1).coerceAtLeast(0) * gapPx
        val availableWidth = (size.width - totalGaps).coerceAtLeast(0f)
        val totalFraction = visibleSegments.sumOf { it.fraction.toDouble() }.toFloat().coerceAtLeast(1f)

        var currentX = 0f
        visibleSegments.forEachIndexed { index, segment ->
            val normalizedFraction = (segment.fraction / totalFraction).coerceIn(0f, 1f)
            val segWidth = (availableWidth * normalizedFraction).coerceAtLeast(3.dp.toPx())
            val remaining = (size.width - currentX).coerceAtLeast(0f)
            val clampedWidth = segWidth.coerceAtMost(remaining)
            if (clampedWidth > 0f) {
                drawRect(
                    color = segment.color,
                    topLeft = Offset(currentX, 0f),
                    size = Size(clampedWidth, size.height)
                )
            }
            currentX += clampedWidth + if (index < visibleSegments.lastIndex) gapPx else 0f
        }
    }
}

@Composable
fun CategorySegmentedBar(
    categories: List<CategorySummary>,
    totalReferenceBytes: Long,
    systemRestrictedBytes: Long = 0L,
    modifier: Modifier = Modifier,
    height: Dp = 12.dp
) {
    val palette = LocalCategoryPalette.current
    val effectiveTotal = totalReferenceBytes.coerceAtLeast(1L)
    val categorySegments = categories.mapNotNull { summary ->
        if (summary.totalBytes <= 0L) {
            null
        } else {
            BarSegment(
                fraction = (summary.totalBytes.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f),
                color = categoryColor(summary.category)
            )
        }
    }
    val allSegments = if (systemRestrictedBytes > 0L) {
        categorySegments + BarSegment(
            fraction = (systemRestrictedBytes.toFloat() / effectiveTotal.toFloat()).coerceIn(0f, 1f),
            color = palette.systemRestricted
        )
    } else {
        categorySegments
    }
    SegmentedStorageBar(segments = allSegments, modifier = modifier, height = height)
}

@Composable
fun ProportionBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val trackColor = LocalCategoryPalette.current.barTrack
    val animatedFraction by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 260),
        label = "proportion_bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(trackColor)
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction.coerceAtLeast(0.015f))
                    .height(height)
                    .clip(RoundedCornerShape(height / 2))
                    .background(color)
            )
        }
    }
}

@Composable
fun NeutralCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = MaterialTheme.shapes.large
    val border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = border,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            border = border,
            content = content
        )
    }
}

@Composable
fun ScanProgressCard(
    progress: ScanProgress,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val phaseTitle = when (progress.phase) {
        ScanPhase.SCANNING_FILES -> stringResource(R.string.scan_phase_files)
        ScanPhase.HASHING_PARTIAL -> stringResource(R.string.scan_phase_partial_hash)
        ScanPhase.HASHING_FULL -> stringResource(R.string.scan_phase_full_hash)
    }

    NeutralCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("scan_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = phaseTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (progress.phase != ScanPhase.SCANNING_FILES && progress.candidatesTotal > 0) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(
                                R.string.scan_candidates_progress,
                                Formatters.formatInteger(progress.candidatesProcessed),
                                Formatters.formatInteger(progress.candidatesTotal)
                            ),
                            style = MonoMetricSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cancel_scan_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_cancel_scan),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.action_cancel_scan))
                }
            }

            if (progress.phase != ScanPhase.SCANNING_FILES && progress.candidatesTotal > 0) {
                val ratio = (progress.candidatesProcessed.toFloat() / progress.candidatesTotal.toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    trackColor = LocalCategoryPalette.current.barTrack
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    trackColor = LocalCategoryPalette.current.barTrack
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scan_files_count_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatInteger(progress.filesAnalyzed),
                        style = MonoMetricMediumStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.scan_bytes_accumulated_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatBytes(progress.bytesAccumulated),
                        style = MonoMetricMediumStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (progress.currentFolderPath.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = progress.currentFolderPath,
                        style = MonoPathStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FileListRow(
    entry: FileEntry,
    parentTotalBytes: Long? = null,
    showRelativePath: Boolean = true,
    showModifiedDate: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = categoryColor(entry.category)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(catColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(entry.category),
                    contentDescription = stringResource(entry.category.labelRes),
                    tint = catColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showRelativePath) {
                    val parentDir = entry.relativePath.substringBeforeLast('/', missingDelimiterValue = "")
                    val pathText = if (parentDir.isEmpty()) "/" else "/$parentDir"
                    Text(
                        text = pathText,
                        style = MonoPathStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (showModifiedDate) {
                    Text(
                        text = formatDateTimeLocalized(entry.lastModifiedMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatBytes(entry.sizeBytes),
                    style = MonoMetricMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (parentTotalBytes != null && parentTotalBytes > 0L) {
                    Text(
                        text = Formatters.formatPercent(entry.sizeBytes, parentTotalBytes),
                        style = MonoMetricSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (parentTotalBytes != null && parentTotalBytes > 0L) {
            ProportionBar(
                fraction = (entry.sizeBytes.toFloat() / parentTotalBytes.toFloat()).coerceIn(0f, 1f),
                color = catColor,
                height = 4.dp
            )
        }
    }
}

@Composable
fun CategoryColorDot(
    color: Color,
    size: Dp = 9.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
