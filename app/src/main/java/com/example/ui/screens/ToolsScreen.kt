package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.RamThumbnailCache
import com.example.domain.model.DiskScanResult
import com.example.domain.model.DuplicateGroup
import com.example.domain.model.FileEntry
import com.example.domain.model.FolderNode
import com.example.domain.model.InspectableItem
import com.example.domain.model.isHiddenPath
import com.example.domain.util.Formatters
import com.example.ui.components.CompactFileRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExplorerControlBar
import com.example.ui.components.FileGridCard
import com.example.ui.components.FileListRow
import com.example.ui.components.HiddenItemsNoticeBar
import com.example.ui.components.NeutralCard
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapEntry
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.sortFilesBy
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoHeroMetricStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle
import com.example.ui.viewmodel.DiskInspectorUiState
import com.example.ui.viewmodel.LargestFilter
import com.example.ui.viewmodel.RecentWindow
import com.example.ui.viewmodel.RecentsEmptySubTab
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.ToolModule
import com.example.ui.viewmodel.ViewMode

@Composable
fun ToolsScreen(
    uiState: DiskInspectorUiState,
    thumbnailCache: RamThumbnailCache,
    onSelectToolModule: (ToolModule) -> Unit,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onSelectLargestFilter: (LargestFilter) -> Unit,
    onSelectRecentsEmptySubTab: (RecentsEmptySubTab) -> Unit,
    onSelectRecentWindow: (RecentWindow) -> Unit,
    onGrantUsageAccessClick: () -> Unit,
    onRefreshAppsClick: () -> Unit,
    onInspectItem: (InspectableItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("tools_screen")
    ) {
        // Barra horizontal de seleção dos 4 módulos especializados
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(ToolModule.entries, key = { it.name }) { module ->
                    val label = when (module) {
                        ToolModule.LARGEST -> stringResource(R.string.tool_tab_largest)
                        ToolModule.DUPLICATES -> stringResource(R.string.tool_tab_duplicates)
                        ToolModule.RECENTS_EMPTY -> stringResource(R.string.tool_tab_recents_empty)
                        ToolModule.APPS -> stringResource(R.string.tool_tab_apps)
                    }
                    FilterChip(
                        selected = uiState.selectedToolModule == module,
                        onClick = { onSelectToolModule(module) },
                        label = { Text(text = label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tool_chip_${module.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (uiState.selectedToolModule) {
            ToolModule.LARGEST -> LargestFilesSection(
                scanResult = uiState.scanResult,
                filter = uiState.largestFilter,
                viewMode = uiState.viewMode,
                sortOption = uiState.sortOption,
                hideHiddenFiles = uiState.hideHiddenFiles,
                thumbnailCache = thumbnailCache,
                onSelectViewMode = onSelectViewMode,
                onSelectSortOption = onSelectSortOption,
                onToggleHideHidden = onToggleHideHidden,
                onSelectFilter = onSelectLargestFilter,
                onInspectItem = onInspectItem
            )
            ToolModule.DUPLICATES -> DuplicatesSection(
                scanResult = uiState.scanResult,
                onInspectItem = onInspectItem
            )
            ToolModule.RECENTS_EMPTY -> RecentsAndEmptySection(
                scanResult = uiState.scanResult,
                subTab = uiState.recentsEmptySubTab,
                recentWindow = uiState.recentWindow,
                viewMode = uiState.viewMode,
                sortOption = uiState.sortOption,
                hideHiddenFiles = uiState.hideHiddenFiles,
                thumbnailCache = thumbnailCache,
                onSelectViewMode = onSelectViewMode,
                onSelectSortOption = onSelectSortOption,
                onToggleHideHidden = onToggleHideHidden,
                onSelectSubTab = onSelectRecentsEmptySubTab,
                onSelectRecentWindow = onSelectRecentWindow,
                onInspectItem = onInspectItem
            )
            ToolModule.APPS -> AppStorageSection(
                hasUsageStatsPermission = uiState.hasUsageStatsPermission,
                isLoadingApps = uiState.isLoadingApps,
                entries = uiState.appStorageEntries,
                onGrantUsageAccessClick = onGrantUsageAccessClick,
                onRefreshAppsClick = onRefreshAppsClick
            )
        }
    }
}

@Composable
private fun LargestFilesSection(
    scanResult: DiskScanResult?,
    filter: LargestFilter,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    thumbnailCache: RamThumbnailCache,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onSelectFilter: (LargestFilter) -> Unit,
    onInspectItem: (InspectableItem) -> Unit
) {
    if (scanResult == null) {
        EmptyStatePanel(
            icon = Icons.Outlined.Storage,
            title = stringResource(R.string.waiting_scan_title),
            subtitle = stringResource(R.string.waiting_scan_largest_desc)
        )
        return
    }

    val thresholdMatches = remember(scanResult, filter) {
        if (filter.minBytes > 0L) {
            scanResult.largestFilesSorted.filter { it.sizeBytes >= filter.minBytes }
        } else {
            scanResult.largestFilesSorted
        }
    }

    val realTotalBytes = remember(thresholdMatches, filter) {
        val limit = filter.limitCount
        val realSlice = if (limit != null) thresholdMatches.take(limit) else thresholdMatches
        realSlice.sumOf { it.sizeBytes }
    }

    val hiddenInScope = remember(thresholdMatches, hideHiddenFiles) {
        if (!hideHiddenFiles) emptyList()
        else thresholdMatches.filter { isHiddenPath(it.relativePath, it.name) }
    }

    val filteredFiles = remember(thresholdMatches, filter, hideHiddenFiles, sortOption) {
        val visible = if (hideHiddenFiles) {
            thresholdMatches.filterNot { isHiddenPath(it.relativePath, it.name) }
        } else {
            thresholdMatches
        }
        val limited = filter.limitCount?.let { visible.take(it) } ?: visible
        sortFilesBy(limited, sortOption)
    }

    val largestBytes = filteredFiles.maxOfOrNull { it.sizeBytes }?.coerceAtLeast(1L)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LargestFilter.entries.forEach { option ->
                val label = when (option) {
                    LargestFilter.TOP_100 -> stringResource(R.string.filter_top_100)
                    LargestFilter.OVER_50_MB -> stringResource(R.string.filter_over_50mb)
                    LargestFilter.OVER_100_MB -> stringResource(R.string.filter_over_100mb)
                }
                FilterChip(
                    selected = filter == option,
                    onClick = { onSelectFilter(option) },
                    label = { Text(text = label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("largest_filter_${option.name.lowercase()}")
                )
            }
        }

        ExplorerControlBar(
            viewMode = viewMode,
            sortOption = sortOption,
            hideHiddenFiles = hideHiddenFiles,
            allowFileCountSort = false,
            onSelectViewMode = onSelectViewMode,
            onSelectSortOption = onSelectSortOption,
            onToggleHideHidden = onToggleHideHidden
        )

        if (hiddenInScope.isNotEmpty()) {
            HiddenItemsNoticeBar(
                hiddenCount = hiddenInScope.size,
                hiddenBytes = hiddenInScope.sumOf { it.sizeBytes },
                onRevealHidden = onToggleHideHidden
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = pluralStringResource(
                    R.plurals.count_files,
                    filteredFiles.size,
                    Formatters.formatInteger(filteredFiles.size)
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.total_label_value, Formatters.formatBytes(realTotalBytes)),
                style = MonoMetricSmallStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (filteredFiles.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Outlined.InsertDriveFile,
                title = stringResource(R.string.largest_empty_title),
                subtitle = stringResource(R.string.largest_empty_desc)
            )
        } else {
            MultiModeFileCollection(
                files = filteredFiles,
                referenceBytes = largestBytes,
                viewMode = viewMode,
                thumbnailCache = thumbnailCache,
                onSwitchToCompact = { onSelectViewMode(ViewMode.COMPACT_LIST) },
                onInspectItem = onInspectItem,
                listTestTag = "largest_files_list"
            )
        }
    }
}

@Composable
private fun MultiModeFileCollection(
    files: List<FileEntry>,
    referenceBytes: Long?,
    viewMode: ViewMode,
    thumbnailCache: RamThumbnailCache,
    onSwitchToCompact: () -> Unit,
    onInspectItem: (InspectableItem) -> Unit,
    listTestTag: String
) {
    when (viewMode) {
        ViewMode.DETAILED_LIST -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(listTestTag),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(files, key = { it.fullPath }) { file ->
                    FileListRow(
                        entry = file,
                        parentTotalBytes = referenceBytes,
                        showRelativePath = true,
                        showModifiedDate = true,
                        onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 66.dp)
                    )
                }
            }
        }

        ViewMode.COMPACT_LIST -> {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(listTestTag),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(files, key = { "c:${it.fullPath}" }) { file ->
                    CompactFileRow(
                        entry = file,
                        onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(start = 46.dp)
                    )
                }
            }
        }

        ViewMode.GRID -> {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(listTestTag),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(files, key = { "g:${it.fullPath}" }) { file ->
                    FileGridCard(
                        entry = file,
                        referenceBytes = referenceBytes,
                        thumbnailCache = thumbnailCache,
                        onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                    )
                }
            }
        }

        ViewMode.TREEMAP -> {
            val entries = files.map { file ->
                TreemapEntry(
                    id = "t:${file.fullPath}",
                    label = file.name,
                    sizeBytes = file.sizeBytes,
                    color = categoryColor(file.category),
                    onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                )
            }
            SquarifiedTreemapView(
                entries = entries,
                totalReferenceBytes = files.sumOf { it.sizeBytes },
                onOtherItemsClick = onSwitchToCompact
            )
        }
    }
}

@Composable
private fun DuplicatesSection(
    scanResult: DiskScanResult?,
    onInspectItem: (InspectableItem) -> Unit
) {
    if (scanResult == null) {
        EmptyStatePanel(
            icon = Icons.Outlined.ContentCopy,
            title = stringResource(R.string.waiting_scan_title),
            subtitle = stringResource(R.string.waiting_scan_duplicates_desc)
        )
        return
    }

    if (scanResult.duplicateGroups.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Outlined.CheckCircle,
            title = stringResource(R.string.duplicates_empty_title),
            subtitle = stringResource(R.string.duplicates_empty_desc)
        )
        return
    }

    val totalExtraCopies = remember(scanResult) {
        scanResult.duplicateGroups.sumOf { (it.files.size - 1).coerceAtLeast(0) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("duplicates_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "duplicates_summary") {
            NeutralCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.duplicates_recoverable_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatBytes(scanResult.totalDuplicateRecoverableBytes),
                        style = MonoHeroMetricStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(
                            R.string.duplicates_summary_detail,
                            scanResult.duplicateGroups.size,
                            totalExtraCopies
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        items(scanResult.duplicateGroups, key = { "${it.fileSizeBytes}:${it.sha256}" }) { group ->
            DuplicateGroupCard(
                group = group,
                onInspectItem = onInspectItem
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    onInspectItem: (InspectableItem) -> Unit
) {
    val firstFile = group.files.first()
    val catColor = categoryColor(firstFile.category)

    NeutralCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(catColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(firstFile.category),
                        contentDescription = stringResource(firstFile.category.labelRes),
                        tint = catColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = firstFile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.duplicates_group_copies,
                            group.files.size,
                            Formatters.formatBytes(group.fileSizeBytes)
                        ),
                        style = MonoMetricSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "+${Formatters.formatBytes(group.wastedBytes)}",
                        style = MonoMetricSmallStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = "SHA-256: ${group.sha256.take(16)}…",
                style = MonoPathStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                group.files.forEachIndexed { index, copy ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onInspectItem(InspectableItem.FileItem(copy)) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MonoMetricSmallStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = copy.fullPath,
                            style = MonoPathStyle,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentsAndEmptySection(
    scanResult: DiskScanResult?,
    subTab: RecentsEmptySubTab,
    recentWindow: RecentWindow,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    thumbnailCache: RamThumbnailCache,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onSelectSubTab: (RecentsEmptySubTab) -> Unit,
    onSelectRecentWindow: (RecentWindow) -> Unit,
    onInspectItem: (InspectableItem) -> Unit
) {
    if (scanResult == null) {
        EmptyStatePanel(
            icon = Icons.Outlined.History,
            title = stringResource(R.string.waiting_scan_title),
            subtitle = stringResource(R.string.waiting_scan_recents_desc)
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = subTab == RecentsEmptySubTab.RECENTS,
                onClick = { onSelectSubTab(RecentsEmptySubTab.RECENTS) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("subtab_recents_button")
            ) {
                Text(text = stringResource(R.string.subtab_recents))
            }
            SegmentedButton(
                selected = subTab == RecentsEmptySubTab.EMPTY_ITEMS,
                onClick = { onSelectSubTab(RecentsEmptySubTab.EMPTY_ITEMS) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("subtab_empty_items_button")
            ) {
                Text(text = stringResource(R.string.subtab_empty_items))
            }
        }

        if (subTab == RecentsEmptySubTab.RECENTS) {
            val allRecents = remember(scanResult, recentWindow) {
                val cutoff = System.currentTimeMillis() - recentWindow.days.toLong() * 24L * 60L * 60L * 1000L
                scanResult.allFiles.filter { it.lastModifiedMillis >= cutoff }
            }

            val realRecentTotalBytes = remember(allRecents) { allRecents.sumOf { it.sizeBytes } }

            val hiddenRecents = remember(allRecents, hideHiddenFiles) {
                if (!hideHiddenFiles) emptyList()
                else allRecents.filter { isHiddenPath(it.relativePath, it.name) }
            }

            val visibleRecents = remember(allRecents, hideHiddenFiles, sortOption) {
                val filtered = if (hideHiddenFiles) {
                    allRecents.filterNot { isHiddenPath(it.relativePath, it.name) }
                } else {
                    allRecents
                }
                sortFilesBy(filtered, sortOption)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = recentWindow == RecentWindow.DAYS_7,
                    onClick = { onSelectRecentWindow(RecentWindow.DAYS_7) },
                    label = { Text(text = stringResource(R.string.filter_last_7_days)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("recent_window_7_days")
                )
                FilterChip(
                    selected = recentWindow == RecentWindow.DAYS_30,
                    onClick = { onSelectRecentWindow(RecentWindow.DAYS_30) },
                    label = { Text(text = stringResource(R.string.filter_last_30_days)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("recent_window_30_days")
                )
            }

            ExplorerControlBar(
                viewMode = viewMode,
                sortOption = sortOption,
                hideHiddenFiles = hideHiddenFiles,
                allowFileCountSort = false,
                onSelectViewMode = onSelectViewMode,
                onSelectSortOption = onSelectSortOption,
                onToggleHideHidden = onToggleHideHidden
            )

            if (hiddenRecents.isNotEmpty()) {
                HiddenItemsNoticeBar(
                    hiddenCount = hiddenRecents.size,
                    hiddenBytes = hiddenRecents.sumOf { it.sizeBytes },
                    onRevealHidden = onToggleHideHidden
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(
                        R.string.recents_modified_count,
                        Formatters.formatInteger(visibleRecents.size)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = Formatters.formatBytes(realRecentTotalBytes),
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (visibleRecents.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Outlined.History,
                    title = stringResource(R.string.recents_empty_title),
                    subtitle = stringResource(R.string.recents_empty_desc, recentWindow.days)
                )
            } else {
                MultiModeFileCollection(
                    files = visibleRecents,
                    referenceBytes = visibleRecents.maxOfOrNull { it.sizeBytes }?.coerceAtLeast(1L),
                    viewMode = viewMode,
                    thumbnailCache = thumbnailCache,
                    onSwitchToCompact = { onSelectViewMode(ViewMode.COMPACT_LIST) },
                    onInspectItem = onInspectItem,
                    listTestTag = "recent_files_list"
                )
            }
        } else {
            val visibleEmptyFolders = remember(scanResult, hideHiddenFiles) {
                if (hideHiddenFiles) {
                    scanResult.emptyFolders.filterNot { isHiddenPath(it.relativePath, it.name) }
                } else {
                    scanResult.emptyFolders
                }
            }
            val visibleZeroFiles = remember(scanResult, hideHiddenFiles) {
                if (hideHiddenFiles) {
                    scanResult.zeroByteFiles.filterNot { isHiddenPath(it.relativePath, it.name) }
                } else {
                    scanResult.zeroByteFiles
                }
            }
            EmptyItemsInspectionList(
                emptyFolders = visibleEmptyFolders,
                zeroByteFiles = visibleZeroFiles,
                onInspectItem = onInspectItem
            )
        }
    }
}

@Composable
private fun EmptyItemsInspectionList(
    emptyFolders: List<FolderNode>,
    zeroByteFiles: List<FileEntry>,
    onInspectItem: (InspectableItem) -> Unit
) {
    if (emptyFolders.isEmpty() && zeroByteFiles.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Outlined.CheckCircle,
            title = stringResource(R.string.empty_items_none_title),
            subtitle = stringResource(R.string.empty_items_none_desc)
        )
        return
    }

    val palette = LocalCategoryPalette.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("empty_items_list"),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "header_empty_folders") {
            SectionStripHeader(
                title = stringResource(R.string.empty_folders_section),
                count = emptyFolders.size
            )
        }

        if (emptyFolders.isEmpty()) {
            item(key = "no_empty_folders") {
                Text(
                    text = stringResource(R.string.empty_folders_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            items(emptyFolders, key = { "empty_dir:${it.fullPath}" }) { folder ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable { onInspectItem(InspectableItem.FolderItem(folder)) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.folderBar.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOff,
                            contentDescription = null,
                            tint = palette.folderBar,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "/${folder.relativePath}",
                            style = MonoPathStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(R.string.zero_items_label),
                        style = MonoMetricSmallStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(start = 64.dp)
                )
            }
        }

        item(key = "header_zero_byte_files") {
            SectionStripHeader(
                title = stringResource(R.string.zero_byte_files_section),
                count = zeroByteFiles.size
            )
        }

        if (zeroByteFiles.isEmpty()) {
            item(key = "no_zero_byte_files") {
                Text(
                    text = stringResource(R.string.zero_byte_files_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            items(zeroByteFiles, key = { "zero_file:${it.fullPath}" }) { file ->
                FileListRow(
                    entry = file,
                    parentTotalBytes = null,
                    showRelativePath = true,
                    showModifiedDate = true,
                    onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(start = 66.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionStripHeader(
    title: String,
    count: Int
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = Formatters.formatInteger(count),
                style = MonoMetricSmallStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
