package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.example.domain.model.CategorySummary
import com.example.domain.model.DiskScanResult
import com.example.domain.model.ExtensionSummary
import com.example.domain.model.FileCategory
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
import com.example.ui.components.ProportionBar
import com.example.ui.components.SquarifiedTreemapView
import com.example.ui.components.TreemapEntry
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.sortFilesBy
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.ViewMode

@Composable
fun CategoriesScreen(
    scanResult: DiskScanResult?,
    selectedCategory: FileCategory?,
    selectedOtherExtension: String?,
    searchQuery: String,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    thumbnailCache: RamThumbnailCache,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onSelectCategory: (FileCategory?) -> Unit,
    onSelectOtherExtension: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onInspectItem: (InspectableItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = selectedCategory != null) {
        onSelectCategory(null)
    }

    if (scanResult == null) {
        EmptyStatePanel(
            icon = Icons.Outlined.Category,
            title = stringResource(R.string.waiting_scan_title),
            subtitle = stringResource(R.string.waiting_scan_categories_desc),
            modifier = modifier
        )
        return
    }

    if (selectedCategory == null) {
        CategoryOverview(
            categories = scanResult.categories,
            totalScannedBytes = scanResult.rootFolder.totalSizeBytes,
            viewMode = viewMode,
            sortOption = sortOption,
            hideHiddenFiles = hideHiddenFiles,
            onSelectViewMode = onSelectViewMode,
            onSelectSortOption = onSelectSortOption,
            onToggleHideHidden = onToggleHideHidden,
            onSelectCategory = onSelectCategory,
            modifier = modifier
        )
    } else {
        val summary = scanResult.categories.firstOrNull { it.category == selectedCategory }
        CategoryDetail(
            category = selectedCategory,
            summary = summary,
            selectedOtherExtension = selectedOtherExtension,
            searchQuery = searchQuery,
            viewMode = viewMode,
            sortOption = sortOption,
            hideHiddenFiles = hideHiddenFiles,
            thumbnailCache = thumbnailCache,
            onSelectViewMode = onSelectViewMode,
            onSelectSortOption = onSelectSortOption,
            onToggleHideHidden = onToggleHideHidden,
            onBack = { onSelectCategory(null) },
            onSelectOtherExtension = onSelectOtherExtension,
            onSearchQueryChange = onSearchQueryChange,
            onInspectItem = onInspectItem,
            modifier = modifier
        )
    }
}

@Composable
private fun CategoryOverview(
    categories: List<CategorySummary>,
    totalScannedBytes: Long,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onSelectCategory: (FileCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryLabels = categories.associate { it.category to stringResource(it.category.labelRes) }
    val sortedCategories = remember(categories, sortOption, categoryLabels) {
        when (sortOption) {
            SortOption.SIZE_DESC -> categories.sortedByDescending { it.totalBytes }
            SortOption.SIZE_ASC -> categories.sortedBy { it.totalBytes }
            SortOption.NAME_ASC -> categories.sortedBy { (categoryLabels[it.category] ?: "").lowercase() }
            SortOption.DATE_DESC -> categories.sortedByDescending { summary ->
                summary.files.maxOfOrNull { it.lastModifiedMillis } ?: 0L
            }
            SortOption.FILE_COUNT_DESC -> categories.sortedByDescending { it.fileCount }
        }
    }

    val denom = totalScannedBytes.coerceAtLeast(1L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("categories_overview_list")
    ) {
        ExplorerControlBar(
            viewMode = viewMode,
            sortOption = sortOption,
            hideHiddenFiles = hideHiddenFiles,
            allowFileCountSort = false,
            showHiddenToggle = true,
            onSelectViewMode = onSelectViewMode,
            onSelectSortOption = onSelectSortOption,
            onToggleHideHidden = onToggleHideHidden
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when (viewMode) {
            ViewMode.DETAILED_LIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sortedCategories, key = { it.category.name }) { summary ->
                        val accent = categoryColor(summary.category)
                        val fraction = (summary.totalBytes.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
                        NeutralCard(
                            onClick = { onSelectCategory(summary.category) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("category_card_${summary.category.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val catLabel = stringResource(summary.category.labelRes)
                                        Icon(
                                            imageVector = categoryIcon(summary.category),
                                            contentDescription = catLabel,
                                            tint = accent,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = stringResource(summary.category.labelRes),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = pluralStringResource(
                                                R.plurals.count_files,
                                                summary.fileCount,
                                                Formatters.formatInteger(summary.fileCount)
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.formatBytes(summary.totalBytes),
                                            style = MonoMetricMediumStyle,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = Formatters.formatPercent(summary.totalBytes, totalScannedBytes),
                                            style = MonoMetricSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                ProportionBar(
                                    fraction = fraction,
                                    color = accent,
                                    height = 6.dp
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }

            ViewMode.COMPACT_LIST -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(sortedCategories, key = { "ccat:${it.category.name}" }) { summary ->
                        val accent = categoryColor(summary.category)
                        val catLabel = stringResource(summary.category.labelRes)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { onSelectCategory(summary.category) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(summary.category),
                                contentDescription = catLabel,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = catLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${Formatters.formatBytes(summary.totalBytes)} · ${Formatters.formatPercent(summary.totalBytes, totalScannedBytes)}",
                                style = MonoMetricSmallStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(start = 48.dp)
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
                    items(sortedCategories, key = { "gcat:${it.category.name}" }) { summary ->
                        val accent = categoryColor(summary.category)
                        val catLabel = stringResource(summary.category.labelRes)
                        val fraction = (summary.totalBytes.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
                        NeutralCard(
                            onClick = { onSelectCategory(summary.category) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(summary.category),
                                        contentDescription = catLabel,
                                        tint = accent,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = catLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = Formatters.formatBytes(summary.totalBytes),
                                        style = MonoMetricMediumStyle,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.category_grid_count_percent,
                                            Formatters.formatInteger(summary.fileCount),
                                            Formatters.formatPercent(summary.totalBytes, totalScannedBytes)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ProportionBar(fraction = fraction, color = accent, height = 5.dp)
                            }
                        }
                    }
                }
            }

            ViewMode.TREEMAP -> {
                val entries = sortedCategories.map { summary ->
                    TreemapEntry(
                        id = "tcat:${summary.category.name}",
                        label = stringResource(summary.category.labelRes),
                        sizeBytes = summary.totalBytes,
                        color = categoryColor(summary.category),
                        onClick = { onSelectCategory(summary.category) }
                    )
                }
                SquarifiedTreemapView(
                    entries = entries,
                    totalReferenceBytes = totalScannedBytes,
                    onOtherItemsClick = { onSelectViewMode(ViewMode.DETAILED_LIST) }
                )
            }
        }
    }
}

@Composable
private fun CategoryDetail(
    category: FileCategory,
    summary: CategorySummary?,
    selectedOtherExtension: String?,
    searchQuery: String,
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    thumbnailCache: RamThumbnailCache,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    onBack: () -> Unit,
    onSelectOtherExtension: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onInspectItem: (InspectableItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val allCategoryFiles = summary?.files ?: emptyList()

    val hiddenFilesInCat = remember(allCategoryFiles, hideHiddenFiles) {
        if (!hideHiddenFiles) emptyList()
        else allCategoryFiles.filter { isHiddenPath(it.relativePath, it.name) }
    }

    val visibleByHiddenRule = remember(allCategoryFiles, hideHiddenFiles) {
        if (hideHiddenFiles) {
            allCategoryFiles.filterNot { isHiddenPath(it.relativePath, it.name) }
        } else {
            allCategoryFiles
        }
    }

    val noExtensionLabel = stringResource(R.string.details_type_no_extension)
    val otherExtensionSummaries = remember(category, visibleByHiddenRule, noExtensionLabel) {
        if (category != FileCategory.OTHER) {
            emptyList()
        } else {
            visibleByHiddenRule
                .groupBy { it.extension.lowercase() }
                .map { (ext, list) ->
                    ExtensionSummary(
                        extensionKey = ext,
                        displayLabel = if (ext.isBlank()) noExtensionLabel else ".$ext",
                        totalBytes = list.sumOf { it.sizeBytes },
                        fileCount = list.size
                    )
                }
                .sortedByDescending { it.totalBytes }
        }
    }

    val filteredFiles = remember(visibleByHiddenRule, selectedOtherExtension, searchQuery, sortOption, category) {
        val byExtension = if (category == FileCategory.OTHER && selectedOtherExtension != null) {
            visibleByHiddenRule.filter { it.extension.lowercase() == selectedOtherExtension }
        } else {
            visibleByHiddenRule
        }
        val trimmed = searchQuery.trim()
        val bySearch = if (trimmed.isEmpty()) {
            byExtension
        } else {
            byExtension.filter { it.name.contains(trimmed, ignoreCase = true) }
        }
        sortFilesBy(bySearch, sortOption)
    }

    val largestInList = filteredFiles.maxOfOrNull { it.sizeBytes }?.coerceAtLeast(1L)
    val realCategoryTotalBytes = summary?.totalBytes ?: 0L

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("category_detail_screen")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("category_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            val categoryDisplayName = stringResource(category.labelRes)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryDisplayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.category_detail_summary,
                        Formatters.formatInteger(filteredFiles.size),
                        Formatters.formatBytes(realCategoryTotalBytes)
                    ),
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text(text = stringResource(R.string.search_files_placeholder)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear_search),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("category_search_input")
        )

        // Detalhamento interativo por extensão dentro de "Outros"
        if (category == FileCategory.OTHER && otherExtensionSummaries.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("other_extensions_bar")
            ) {
                item(key = "ext_all") {
                    FilterChip(
                        selected = selectedOtherExtension == null,
                        onClick = { onSelectOtherExtension(null) },
                        label = { Text(text = stringResource(R.string.other_extensions_all)) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(otherExtensionSummaries, key = { "ext:${it.extensionKey}" }) { extSummary ->
                    FilterChip(
                        selected = selectedOtherExtension == extSummary.extensionKey,
                        onClick = { onSelectOtherExtension(extSummary.extensionKey) },
                        label = {
                            Text(
                                text = "${extSummary.displayLabel} · ${Formatters.formatBytes(extSummary.totalBytes)} (${extSummary.fileCount})"
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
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

        if (hiddenFilesInCat.isNotEmpty()) {
            HiddenItemsNoticeBar(
                hiddenCount = hiddenFilesInCat.size,
                hiddenBytes = hiddenFilesInCat.sumOf { it.sizeBytes },
                onRevealHidden = onToggleHideHidden
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (filteredFiles.isEmpty()) {
            val catTitle = stringResource(category.labelRes)
            EmptyStatePanel(
                icon = Icons.Outlined.SearchOff,
                title = stringResource(R.string.category_no_files_title),
                subtitle = if (searchQuery.isNotBlank() || selectedOtherExtension != null) {
                    stringResource(R.string.category_no_files_search_desc, catTitle)
                } else if (hiddenFilesInCat.isNotEmpty()) {
                    stringResource(R.string.category_no_files_hidden_desc)
                } else {
                    stringResource(R.string.category_no_files_empty_desc, catTitle)
                }
            )
        } else {
            when (viewMode) {
                ViewMode.DETAILED_LIST -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(filteredFiles, key = { it.fullPath }) { entry ->
                            FileListRow(
                                entry = entry,
                                parentTotalBytes = largestInList,
                                showRelativePath = true,
                                showModifiedDate = true,
                                onClick = { onInspectItem(InspectableItem.FileItem(entry)) }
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
                        items(filteredFiles, key = { "c:${it.fullPath}" }) { entry ->
                            CompactFileRow(
                                entry = entry,
                                onClick = { onInspectItem(InspectableItem.FileItem(entry)) }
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
                        items(filteredFiles, key = { "g:${it.fullPath}" }) { entry ->
                            FileGridCard(
                                entry = entry,
                                referenceBytes = largestInList,
                                thumbnailCache = thumbnailCache,
                                onClick = { onInspectItem(InspectableItem.FileItem(entry)) }
                            )
                        }
                    }
                }

                ViewMode.TREEMAP -> {
                    val catColor = categoryColor(category)
                    val entries = filteredFiles.map { file ->
                        TreemapEntry(
                            id = "t:${file.fullPath}",
                            label = file.name,
                            sizeBytes = file.sizeBytes,
                            color = catColor,
                            onClick = { onInspectItem(InspectableItem.FileItem(file)) }
                        )
                    }
                    SquarifiedTreemapView(
                        entries = entries,
                        totalReferenceBytes = filteredFiles.sumOf { it.sizeBytes },
                        onOtherItemsClick = { onSelectViewMode(ViewMode.COMPACT_LIST) }
                    )
                }
            }
        }
    }
}
