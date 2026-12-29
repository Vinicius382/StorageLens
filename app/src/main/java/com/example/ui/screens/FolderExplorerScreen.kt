package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.media.RamThumbnailCache
import com.example.domain.model.DiskScanResult
import com.example.domain.model.FolderNode
import com.example.domain.model.InspectableItem
import com.example.domain.model.isHiddenName
import com.example.domain.util.Formatters
import com.example.domain.util.formatFolderCountsLocalized
import com.example.ui.components.CompactFileRow
import com.example.ui.components.CompactFolderRow
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.ExplorerControlBar
import com.example.ui.components.FileGridCard
import com.example.ui.components.FileListRow
import com.example.ui.components.FolderGridCard
import com.example.ui.components.HiddenItemsNoticeBar
import com.example.ui.components.ProportionBar
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapEntry
import com.example.ui.components.categoryColor
import com.example.ui.components.sortFilesBy
import com.example.ui.components.sortFoldersBy
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.ViewMode

@Composable
fun FolderExplorerScreen(
    scanResult: DiskScanResult?,
    breadcrumbNodes: List<FolderNode>,
    currentFolder: FolderNode?,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    thumbnailCache: RamThumbnailCache,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onNavigateIntoFolder: (FolderNode) -> Unit,
    onBreadcrumbClick: (Int) -> Unit,
    onNavigateUp: () -> Boolean,
    onInspectItem: (InspectableItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = breadcrumbNodes.size > 1) {
        onNavigateUp()
    }

    if (scanResult == null || currentFolder == null) {
        EmptyStatePanel(
            icon = Icons.Outlined.FolderOpen,
            title = stringResource(R.string.waiting_scan_title),
            subtitle = stringResource(R.string.waiting_scan_folders_desc),
            modifier = modifier
        )
        return
    }

    val breadcrumbListState = rememberLazyListState()
    LaunchedEffect(breadcrumbNodes.size) {
        if (breadcrumbNodes.isNotEmpty()) {
            breadcrumbListState.animateScrollToItem(breadcrumbNodes.lastIndex)
        }
    }

    // Filtra itens ocultos apenas para exibição — os totais reais da pasta permanecem intactos
    val visibleFolders = remember(currentFolder, hideHiddenFiles, sortOption) {
        val filtered = if (hideHiddenFiles) {
            currentFolder.childrenFolders.filterNot { isHiddenName(it.name) }
        } else {
            currentFolder.childrenFolders
        }
        sortFoldersBy(filtered, sortOption)
    }

    val visibleFiles = remember(currentFolder, hideHiddenFiles, sortOption) {
        val filtered = if (hideHiddenFiles) {
            currentFolder.childrenFiles.filterNot { isHiddenName(it.name) }
        } else {
            currentFolder.childrenFiles
        }
        sortFilesBy(filtered, sortOption)
    }

    val hiddenChildrenCount = remember(currentFolder, hideHiddenFiles) {
        if (!hideHiddenFiles) 0
        else {
            currentFolder.childrenFolders.count { isHiddenName(it.name) } +
                currentFolder.childrenFiles.count { isHiddenName(it.name) }
        }
    }

    val hiddenChildrenBytes = remember(currentFolder, hideHiddenFiles) {
        if (!hideHiddenFiles) 0L
        else {
            currentFolder.childrenFolders.filter { isHiddenName(it.name) }.sumOf { it.totalSizeBytes } +
                currentFolder.childrenFiles.filter { isHiddenName(it.name) }.sumOf { it.sizeBytes }
        }
    }

    val parentTotal = currentFolder.totalSizeBytes.coerceAtLeast(1L)
    val palette = LocalCategoryPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("folder_explorer_screen")
    ) {
        // Barra de Breadcrumb interativa no topo
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            LazyRow(
                state = breadcrumbListState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("folder_breadcrumb_bar")
            ) {
                itemsIndexed(breadcrumbNodes, key = { _, node -> node.fullPath }) { index, node ->
                    val isCurrent = index == breadcrumbNodes.lastIndex
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = !isCurrent) { onBreadcrumbClick(index) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val crumbLabel = if (node.relativePath.isEmpty()) {
                                stringResource(R.string.dashboard_storage_title)
                            } else {
                                node.name
                            }
                            Text(
                                text = crumbLabel,
                                style = if (isCurrent) {
                                    MaterialTheme.typography.titleSmall
                                } else {
                                    MaterialTheme.typography.bodyMedium
                                },
                                color = if (isCurrent) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isCurrent) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Resumo real da pasta atual (sempre preservando bytes de itens ocultos)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = Formatters.formatBytes(currentFolder.totalSizeBytes),
                    style = MonoMetricMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatFolderCountsLocalized(
                        subfolders = currentFolder.totalSubfolderCount,
                        files = currentFolder.totalFileCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { onInspectItem(InspectableItem.FolderItem(currentFolder)) },
                modifier = Modifier.testTag("inspect_current_folder_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.action_details),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Controles de visualização (4 modos), ordenação (inclui Mais arquivos) e filtro de ocultos
        ExplorerControlBar(
            viewMode = viewMode,
            sortOption = sortOption,
            hideHiddenFiles = hideHiddenFiles,
            allowFileCountSort = true,
            onSelectViewMode = onSelectViewMode,
            onSelectSortOption = onSelectSortOption,
            onToggleHideHidden = onToggleHideHidden
        )

        if (hiddenChildrenCount > 0) {
            HiddenItemsNoticeBar(
                hiddenCount = hiddenChildrenCount,
                hiddenBytes = hiddenChildrenBytes,
                onRevealHidden = onToggleHideHidden
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (visibleFolders.isEmpty() && visibleFiles.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Outlined.FolderOpen,
                title = if (hiddenChildrenCount > 0) {
                    stringResource(R.string.folder_only_hidden_title)
                } else {
                    stringResource(R.string.folder_empty_title)
                },
                subtitle = if (hiddenChildrenCount > 0) {
                    stringResource(R.string.folder_only_hidden_desc, hiddenChildrenCount)
                } else {
                    stringResource(R.string.folder_empty_desc)
                }
            )
        } else {
            when (viewMode) {
                ViewMode.DETAILED_LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(
                            items = visibleFolders,
                            key = { "dir:${it.fullPath}" }
                        ) { subFolder ->
                            FolderHierarchyRow(
                                folder = subFolder,
                                parentTotalBytes = parentTotal,
                                onOpenFolder = { onNavigateIntoFolder(subFolder) },
                                onInspectFolder = { onInspectItem(InspectableItem.FolderItem(subFolder)) }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(start = 66.dp)
                            )
                        }

                        items(
                            items = visibleFiles,
                            key = { "file:${it.fullPath}" }
                        ) { file ->
                            FileListRow(
                                entry = file,
                                parentTotalBytes = parentTotal,
                                showRelativePath = false,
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
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(
                            items = visibleFolders,
                            key = { "cdir:${it.fullPath}" }
                        ) { subFolder ->
                            CompactFolderRow(
                                folder = subFolder,
                                parentTotalBytes = parentTotal,
                                onOpenFolder = { onNavigateIntoFolder(subFolder) },
                                onInspectFolder = { onInspectItem(InspectableItem.FolderItem(subFolder)) }
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(start = 46.dp)
                            )
                        }

                        items(
                            items = visibleFiles,
                            key = { "cfile:${it.fullPath}" }
                        ) { file ->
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
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = visibleFolders,
                            key = { "gdir:${it.fullPath}" }
                        ) { subFolder ->
                            FolderGridCard(
                                folder = subFolder,
                                parentTotalBytes = parentTotal,
                                onOpenFolder = { onNavigateIntoFolder(subFolder) },
                                onInspectFolder = { onInspectItem(InspectableItem.FolderItem(subFolder)) }
                            )
                        }

                        items(
                            items = visibleFiles,
                            key = { "gfile:${it.fullPath}" }
                        ) { file ->
                            FileGridCard(
                                entry = file,
                                referenceBytes = parentTotal,
                                thumbnailCache = thumbnailCache,
                                onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                            )
                        }
                    }
                }

                ViewMode.TREEMAP -> {
                    val treemapEntries = buildList {
                        visibleFolders.forEach { subFolder ->
                            add(
                                TreemapEntry(
                                    id = "tdir:${subFolder.fullPath}",
                                    label = subFolder.name,
                                    sizeBytes = subFolder.totalSizeBytes,
                                    color = palette.folderBar,
                                    onClick = { onNavigateIntoFolder(subFolder) }
                                )
                            )
                        }
                        visibleFiles.forEach { file ->
                            add(
                                TreemapEntry(
                                    id = "tfile:${file.fullPath}",
                                    label = file.name,
                                    sizeBytes = file.sizeBytes,
                                    color = categoryColor(file.category),
                                    onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                                )
                            )
                        }
                    }

                    if (treemapEntries.none { it.sizeBytes > 0L }) {
                        EmptyStatePanel(
                            icon = Icons.Outlined.FolderOpen,
                            title = stringResource(R.string.treemap_zero_bytes_title),
                            subtitle = stringResource(R.string.treemap_zero_bytes_desc)
                        )
                    } else {
                        SquarifiedTreemapView(
                            entries = treemapEntries,
                            totalReferenceBytes = parentTotal,
                            onOtherItemsClick = { onSelectViewMode(ViewMode.COMPACT_LIST) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderHierarchyRow(
    folder: FolderNode,
    parentTotalBytes: Long,
    onOpenFolder: () -> Unit,
    onInspectFolder: () -> Unit
) {
    val palette = LocalCategoryPalette.current
    val ratio = if (parentTotalBytes > 0L) {
        (folder.totalSizeBytes.toFloat() / parentTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenFolder)
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    .background(palette.folderBar.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = folder.name,
                    tint = palette.folderBar,
                    modifier = Modifier.size(20.dp)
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
                    text = formatFolderCountsLocalized(
                        subfolders = folder.totalSubfolderCount,
                        files = folder.totalFileCount
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Formatters.formatBytes(folder.totalSizeBytes),
                    style = MonoMetricMediumStyle,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = Formatters.formatPercent(folder.totalSizeBytes, parentTotalBytes),
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

        // Barra de proporção visual estilo ES File Explorer
        Box(modifier = Modifier.padding(end = 12.dp)) {
            ProportionBar(
                fraction = ratio,
                color = palette.folderBar,
                height = 5.dp
            )
        }
    }
}
