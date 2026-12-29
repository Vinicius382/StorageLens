package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.CategorySummary
import com.example.domain.model.DiskScanResult
import com.example.domain.model.VolumeStorageInfo
import com.example.domain.util.Formatters
import com.example.domain.util.formatFolderCountsLocalized
import com.example.ui.components.CategoryColorDot
import com.example.ui.components.CategorySegmentedBar
import com.example.ui.components.NeutralCard
import com.example.ui.components.ProportionBar
import com.example.ui.components.ScanProgressCard
import com.example.ui.components.categoryColor
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoHeroMetricStyle
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle
import com.example.ui.viewmodel.DiskInspectorUiState
import com.example.ui.viewmodel.MainTab
import com.example.ui.viewmodel.ScanStatus
import com.example.ui.viewmodel.ToolModule

@Composable
fun DashboardScreen(
    uiState: DiskInspectorUiState,
    onCancelScan: () -> Unit,
    onOpenModule: (MainTab, ToolModule?) -> Unit,
    modifier: Modifier = Modifier
) {
    val result = uiState.scanResult
    val volume = result?.volumeInfo ?: uiState.volumePreview
    val palette = LocalCategoryPalette.current

    val recent7DaysBytes = remember(result) {
        if (result == null) 0L
        else {
            val cutoff = System.currentTimeMillis() - 7L * 24L * 60L * 60L * 1000L
            result.allFiles.filter { it.lastModifiedMillis >= cutoff }.sumOf { it.sizeBytes }
        }
    }

    val top100Bytes = remember(result) {
        result?.largestFilesSorted?.take(100)?.sumOf { it.sizeBytes } ?: 0L
    }

    val totalAppBytes = remember(uiState.appStorageEntries) {
        uiState.appStorageEntries.sumOf { it.totalBytes }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Selos discretos de privacidade
        item(key = "privacy_badges") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    icon = Icons.Outlined.Lock,
                    label = stringResource(R.string.badge_read_only)
                )
                StatusPill(
                    icon = Icons.Outlined.WifiOff,
                    label = stringResource(R.string.badge_offline)
                )
            }
        }

        // Progresso em tempo real ou aviso de cancelamento
        if (uiState.scanStatus == ScanStatus.SCANNING) {
            item(key = "scan_progress") {
                ScanProgressCard(
                    progress = uiState.scanProgress,
                    onCancel = onCancelScan
                )
            }
        } else if (uiState.scanStatus == ScanStatus.CANCELLED) {
            item(key = "scan_cancelled") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.scan_cancelled_banner),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Cartão Principal: Visão Geral do Armazenamento
        item(key = "storage_hero") {
            StorageOverviewHeroCard(
                volume = volume,
                result = result
            )
        }

        // Título dos Módulos
        item(key = "modules_header") {
            Text(
                text = stringResource(R.string.dashboard_modules_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        // Cards de acesso rápido para os 6 módulos restantes
        item(key = "modules_grid") {
            val emptyItemsCount = (result?.emptyFolders?.size ?: 0) + (result?.zeroByteFiles?.size ?: 0)
            val cards = listOf(
                ModuleCardSpec(
                    testTag = "module_card_folders",
                    icon = Icons.Outlined.Folder,
                    accent = palette.folderBar,
                    title = stringResource(R.string.module_folders_title),
                    subtitle = stringResource(R.string.module_folders_subtitle),
                    metric = if (result != null) Formatters.formatBytes(result.rootFolder.totalSizeBytes) else "—",
                    secondary = if (result != null) {
                        formatFolderCountsLocalized(
                            result.rootFolder.totalSubfolderCount,
                            result.rootFolder.totalFileCount
                        )
                    } else stringResource(R.string.dashboard_waiting_scan),
                    onClick = { onOpenModule(MainTab.FOLDERS, null) }
                ),
                ModuleCardSpec(
                    testTag = "module_card_categories",
                    icon = Icons.Outlined.Category,
                    accent = palette.images,
                    title = stringResource(R.string.module_categories_title),
                    subtitle = stringResource(R.string.module_categories_subtitle),
                    metric = if (result != null) Formatters.formatBytes(result.rootFolder.totalSizeBytes) else "—",
                    secondary = if (result != null) {
                        stringResource(
                            R.string.module_categories_files_in_7,
                            Formatters.formatInteger(result.allFiles.size)
                        )
                    } else stringResource(R.string.module_categories_7_groups),
                    onClick = { onOpenModule(MainTab.CATEGORIES, null) }
                ),
                ModuleCardSpec(
                    testTag = "module_card_largest",
                    icon = Icons.AutoMirrored.Outlined.InsertDriveFile,
                    accent = palette.videos,
                    title = stringResource(R.string.module_largest_title),
                    subtitle = stringResource(R.string.module_largest_subtitle),
                    metric = if (result != null) Formatters.formatBytes(top100Bytes) else "—",
                    secondary = if (result != null) {
                        val over50 = result.largestFilesSorted.count { it.sizeBytes >= 50L * 1024L * 1024L }
                        stringResource(R.string.module_largest_over_50mb_count, over50)
                    } else stringResource(R.string.module_largest_default_hint),
                    onClick = { onOpenModule(MainTab.TOOLS, ToolModule.LARGEST) }
                ),
                ModuleCardSpec(
                    testTag = "module_card_duplicates",
                    icon = Icons.Outlined.ContentCopy,
                    accent = palette.apks,
                    title = stringResource(R.string.module_duplicates_title),
                    subtitle = stringResource(R.string.module_duplicates_subtitle),
                    metric = if (result != null) Formatters.formatBytes(result.totalDuplicateRecoverableBytes) else "—",
                    secondary = if (result != null) {
                        val groups = result.duplicateGroups.size
                        pluralStringResource(R.plurals.count_duplicate_groups, groups, groups)
                    } else stringResource(R.string.module_duplicates_3stage_hint),
                    onClick = { onOpenModule(MainTab.TOOLS, ToolModule.DUPLICATES) }
                ),
                ModuleCardSpec(
                    testTag = "module_card_recents_empty",
                    icon = Icons.Outlined.History,
                    accent = palette.audio,
                    title = stringResource(R.string.module_recents_empty_title),
                    subtitle = stringResource(R.string.module_recents_empty_subtitle),
                    metric = if (result != null) Formatters.formatBytes(recent7DaysBytes) else "—",
                    secondary = if (result != null) {
                        stringResource(R.string.module_recents_empty_summary, emptyItemsCount)
                    } else stringResource(R.string.module_recents_empty_hint),
                    onClick = { onOpenModule(MainTab.TOOLS, ToolModule.RECENTS_EMPTY) }
                ),
                ModuleCardSpec(
                    testTag = "module_card_apps",
                    icon = Icons.Outlined.Apps,
                    accent = palette.documents,
                    title = stringResource(R.string.module_apps_title),
                    subtitle = stringResource(R.string.module_apps_subtitle),
                    metric = when {
                        !uiState.hasUsageStatsPermission -> stringResource(R.string.module_apps_optional)
                        uiState.isLoadingApps -> stringResource(R.string.module_apps_calculating)
                        else -> Formatters.formatBytes(totalAppBytes)
                    },
                    secondary = when {
                        !uiState.hasUsageStatsPermission -> stringResource(R.string.module_apps_requires_usage)
                        else -> stringResource(R.string.module_apps_analyzed_count, uiState.appStorageEntries.size)
                    },
                    onClick = { onOpenModule(MainTab.TOOLS, ToolModule.APPS) }
                )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 600.dp) 3 else 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    cards.chunked(columns).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowCards.forEach { card ->
                                ModuleQuickCard(
                                    spec = card,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowCards.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusPill(
    icon: ImageVector,
    label: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StorageOverviewHeroCard(
    volume: VolumeStorageInfo,
    result: DiskScanResult?
) {
    val systemRestrictedBytes = result?.systemRestrictedBytes ?: 0L
    val chartReferenceBytes = if (volume.usedBytes > 0L) {
        volume.usedBytes
    } else {
        (result?.rootFolder?.totalSizeBytes ?: 0L) + systemRestrictedBytes
    }

    NeutralCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.dashboard_storage_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = volume.rootPath,
                        style = MonoPathStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = Formatters.formatPercent(volume.usedBytes, volume.totalBytes),
                        style = MonoMetricMediumStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = Formatters.formatBytes(volume.usedBytes),
                    style = MonoHeroMetricStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.dashboard_of_total, Formatters.formatBytes(volume.totalBytes)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            // Barra horizontal segmentada por categoria + fatia Sistema / Restrito
            if (result != null && chartReferenceBytes > 0L) {
                CategorySegmentedBar(
                    categories = result.categories,
                    totalReferenceBytes = chartReferenceBytes,
                    systemRestrictedBytes = systemRestrictedBytes,
                    height = 12.dp
                )
            } else {
                ProportionBar(
                    fraction = volume.usedFraction,
                    color = MaterialTheme.colorScheme.primary,
                    height = 12.dp
                )
            }

            // Resumo Total / Ocupado / Livre
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                VolumeMetricColumn(
                    label = stringResource(R.string.dashboard_used),
                    value = Formatters.formatBytes(volume.usedBytes),
                    alignment = Alignment.Start
                )
                VolumeMetricColumn(
                    label = stringResource(R.string.dashboard_free),
                    value = Formatters.formatBytes(volume.freeBytes),
                    alignment = Alignment.CenterHorizontally
                )
                VolumeMetricColumn(
                    label = stringResource(R.string.dashboard_total),
                    value = Formatters.formatBytes(volume.totalBytes),
                    alignment = Alignment.End
                )
            }

            // Legenda compacta por categoria + Sistema / Restrito
            if (result != null && chartReferenceBytes > 0L) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                CategoryLegendGrid(
                    categories = result.categories,
                    systemRestrictedBytes = systemRestrictedBytes,
                    totalReferenceBytes = chartReferenceBytes
                )
                if (systemRestrictedBytes > 0L) {
                    Text(
                        text = stringResource(R.string.dashboard_system_restricted_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeMetricColumn(
    label: String,
    value: String,
    alignment: Alignment.Horizontal
) {
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricMediumStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private data class LegendEntry(
    val label: String,
    val bytes: Long,
    val color: Color
)

@Composable
private fun CategoryLegendGrid(
    categories: List<CategorySummary>,
    systemRestrictedBytes: Long,
    totalReferenceBytes: Long
) {
    val palette = LocalCategoryPalette.current
    val systemLabel = stringResource(R.string.dashboard_system_restricted)

    val legendItems = buildList {
        categories.forEach { summary ->
            add(
                LegendEntry(
                    label = stringResource(summary.category.labelRes),
                    bytes = summary.totalBytes,
                    color = categoryColor(summary.category)
                )
            )
        }
        if (systemRestrictedBytes > 0L) {
            add(
                LegendEntry(
                    label = systemLabel,
                    bytes = systemRestrictedBytes,
                    color = palette.systemRestricted
                )
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        legendItems.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { entry ->
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryColorDot(color = entry.color)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${Formatters.formatBytes(entry.bytes)} • ${Formatters.formatPercent(entry.bytes, totalReferenceBytes)}",
                                style = MonoMetricSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private data class ModuleCardSpec(
    val testTag: String,
    val icon: ImageVector,
    val accent: Color,
    val title: String,
    val subtitle: String,
    val metric: String,
    val secondary: String,
    val onClick: () -> Unit
)

@Composable
private fun ModuleQuickCard(
    spec: ModuleCardSpec,
    modifier: Modifier = Modifier
) {
    NeutralCard(
        onClick = spec.onClick,
        modifier = modifier.testTag(spec.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(spec.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.title,
                    tint = spec.accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = spec.metric,
                    style = MonoMetricMediumStyle,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = spec.secondary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
