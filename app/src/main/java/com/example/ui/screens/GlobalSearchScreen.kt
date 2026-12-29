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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.DiskScanResult
import com.example.domain.model.FolderNode
import com.example.domain.model.InspectableItem
import com.example.domain.model.isHiddenPath
import com.example.domain.util.Formatters
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.FileListRow
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle
import com.example.ui.viewmodel.GlobalSearchScope

@Composable
fun GlobalSearchScreen(
    scanResult: DiskScanResult?,
    query: String,
    scope: GlobalSearchScope,
    hideHiddenFiles: Boolean,
    onQueryChange: (String) -> Unit,
    onScopeChange: (GlobalSearchScope) -> Unit,
    onToggleHideHidden: () -> Unit,
    onClose: () -> Unit,
    onOpenFolder: (FolderNode) -> Unit,
    onInspectItem: (InspectableItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    val trimmed = query.trim()

    val matchingFolders = remember(scanResult, trimmed, scope, hideHiddenFiles) {
        if (scanResult == null || trimmed.isEmpty() || scope == GlobalSearchScope.FILES) {
            emptyList()
        } else {
            scanResult.allFolders
                .asSequence()
                .filter { folder ->
                    (!hideHiddenFiles || !isHiddenPath(folder.relativePath, folder.name)) &&
                        (folder.name.contains(trimmed, ignoreCase = true) ||
                            folder.relativePath.contains(trimmed, ignoreCase = true))
                }
                .take(150)
                .toList()
        }
    }

    val matchingFiles = remember(scanResult, trimmed, scope, hideHiddenFiles) {
        if (scanResult == null || trimmed.isEmpty() || scope == GlobalSearchScope.FOLDERS) {
            emptyList()
        } else {
            scanResult.largestFilesSorted
                .asSequence()
                .filter { file ->
                    (!hideHiddenFiles || !isHiddenPath(file.relativePath, file.name)) &&
                        (file.name.contains(trimmed, ignoreCase = true) ||
                            file.relativePath.contains(trimmed, ignoreCase = true))
                }
                .take(250)
                .toList()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("global_search_screen")
    ) {
        // Barra de busca no topo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("global_search_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.action_back)
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(text = stringResource(R.string.global_search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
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
                    .weight(1f)
                    .testTag("global_search_input")
            )
        }

        // Chips de escopo + filtro de ocultos
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(GlobalSearchScope.entries, key = { it.name }) { option ->
                val label = when (option) {
                    GlobalSearchScope.ALL -> stringResource(R.string.global_search_scope_all)
                    GlobalSearchScope.FOLDERS -> stringResource(R.string.global_search_scope_folders)
                    GlobalSearchScope.FILES -> stringResource(R.string.global_search_scope_files)
                }
                FilterChip(
                    selected = scope == option,
                    onClick = { onScopeChange(option) },
                    label = { Text(text = label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("global_search_scope_${option.name.lowercase()}")
                )
            }

            item(key = "search_hidden_toggle") {
                FilterChip(
                    selected = hideHiddenFiles,
                    onClick = onToggleHideHidden,
                    label = {
                        Text(
                            text = if (hideHiddenFiles) {
                                stringResource(R.string.hidden_filter_active)
                            } else {
                                stringResource(R.string.hidden_filter_showing)
                            }
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (hideHiddenFiles) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when {
            scanResult == null -> {
                EmptyStatePanel(
                    icon = Icons.Outlined.Search,
                    title = stringResource(R.string.global_search_no_index_title),
                    subtitle = stringResource(R.string.global_search_no_index_desc)
                )
            }

            trimmed.isEmpty() -> {
                EmptyStatePanel(
                    icon = Icons.Outlined.Search,
                    title = stringResource(R.string.global_search_prompt_title),
                    subtitle = stringResource(
                        R.string.global_search_prompt_desc,
                        Formatters.formatInteger(scanResult.allFiles.size)
                    )
                )
            }

            matchingFolders.isEmpty() && matchingFiles.isEmpty() -> {
                EmptyStatePanel(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.global_search_no_results_title, trimmed),
                    subtitle = if (hideHiddenFiles) {
                        stringResource(R.string.global_search_no_results_hidden_desc)
                    } else {
                        stringResource(R.string.global_search_no_results_desc)
                    }
                )
            }

            else -> {
                val palette = LocalCategoryPalette.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("global_search_results"),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    if (matchingFolders.isNotEmpty()) {
                        item(key = "search_folders_header") {
                            SearchSectionHeader(
                                title = stringResource(R.string.global_search_scope_folders),
                                count = matchingFolders.size
                            )
                        }
                        items(matchingFolders, key = { "sf:${it.fullPath}" }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clickable { onOpenFolder(folder) }
                                    .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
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
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = folder.name,
                                        tint = palette.folderBar,
                                        modifier = Modifier.size(19.dp)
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
                                    text = Formatters.formatBytes(folder.totalSizeBytes),
                                    style = MonoMetricMediumStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                IconButton(
                                    onClick = { onInspectItem(InspectableItem.FolderItem(folder)) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = stringResource(R.string.action_details),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(start = 64.dp)
                            )
                        }
                    }

                    if (matchingFiles.isNotEmpty()) {
                        item(key = "search_files_header") {
                            SearchSectionHeader(
                                title = stringResource(R.string.global_search_scope_files),
                                count = matchingFiles.size
                            )
                        }
                        items(matchingFiles, key = { "sfile:${it.fullPath}" }) { file ->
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
        }
    }
}

@Composable
private fun SearchSectionHeader(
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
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
