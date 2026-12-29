package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewHeadline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.util.Formatters
import com.example.ui.viewmodel.SortOption
import com.example.ui.viewmodel.ViewMode

@Composable
fun ExplorerControlBar(
    viewMode: ViewMode,
    sortOption: SortOption,
    hideHiddenFiles: Boolean,
    allowFileCountSort: Boolean,
    showHiddenToggle: Boolean = true,
    onSelectViewMode: (ViewMode) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onToggleHideHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val effectiveSort = if (!allowFileCountSort && sortOption == SortOption.FILE_COUNT_DESC) {
        SortOption.SIZE_DESC
    } else {
        sortOption
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("explorer_control_bar"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Seletor de modo de visualização (4 modos)
        item(key = "view_mode_chip") {
            Box {
                FilterChip(
                    selected = viewMode != ViewMode.DETAILED_LIST,
                    onClick = { viewMenuExpanded = true },
                    label = { Text(text = viewModeShortLabel(viewMode)) },
                    leadingIcon = {
                        Icon(
                            imageVector = viewModeIcon(viewMode),
                            contentDescription = stringResource(R.string.view_mode_label),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("view_mode_selector")
                )

                DropdownMenu(
                    expanded = viewMenuExpanded,
                    onDismissRequest = { viewMenuExpanded = false }
                ) {
                    ViewMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(text = viewModeFullLabel(mode)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = viewModeIcon(mode),
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                            },
                            trailingIcon = if (mode == viewMode) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                viewMenuExpanded = false
                                onSelectViewMode(mode)
                            },
                            modifier = Modifier.testTag("view_mode_option_${mode.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 2. Seletor de ordenação
        item(key = "sort_chip") {
            val availableSorts = if (allowFileCountSort) {
                SortOption.entries
            } else {
                SortOption.entries.filter { it != SortOption.FILE_COUNT_DESC }
            }

            Box {
                FilterChip(
                    selected = effectiveSort != SortOption.SIZE_DESC,
                    onClick = { sortMenuExpanded = true },
                    label = { Text(text = sortOptionLabel(effectiveSort)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = stringResource(R.string.sort_label),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sort_selector")
                )

                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    availableSorts.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(text = sortOptionLabel(option)) },
                            trailingIcon = if (option == effectiveSort) {
                                {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                sortMenuExpanded = false
                                onSelectSortOption(option)
                            },
                            modifier = Modifier.testTag("sort_option_${option.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // 3. Filtro de arquivos ocultos com ponto (inicia ativado por padrão)
        if (showHiddenToggle) {
            item(key = "hidden_toggle_chip") {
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
                            imageVector = if (hideHiddenFiles) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("hidden_files_toggle")
                )
            }
        }
    }
}

@Composable
fun HiddenItemsNoticeBar(
    hiddenCount: Int,
    hiddenBytes: Long,
    onRevealHidden: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (hiddenCount <= 0) return

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.VisibilityOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val hiddenCountText = pluralStringResource(
                    R.plurals.count_hidden_items,
                    hiddenCount,
                    hiddenCount
                )
                Text(
                    text = stringResource(
                        R.string.hidden_notice_format,
                        hiddenCountText,
                        Formatters.formatBytes(hiddenBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(
                onClick = onRevealHidden,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("reveal_hidden_button")
            ) {
                Text(text = stringResource(R.string.hidden_filter_show_action))
            }
        }
    }
}

private fun viewModeIcon(mode: ViewMode): ImageVector {
    return when (mode) {
        ViewMode.DETAILED_LIST -> Icons.AutoMirrored.Outlined.ViewList
        ViewMode.COMPACT_LIST -> Icons.Outlined.ViewHeadline
        ViewMode.GRID -> Icons.Outlined.GridView
        ViewMode.TREEMAP -> Icons.Outlined.Dashboard
    }
}

@Composable
private fun viewModeShortLabel(mode: ViewMode): String {
    return when (mode) {
        ViewMode.DETAILED_LIST -> stringResource(R.string.view_mode_detailed_short)
        ViewMode.COMPACT_LIST -> stringResource(R.string.view_mode_compact_short)
        ViewMode.GRID -> stringResource(R.string.view_mode_grid)
        ViewMode.TREEMAP -> stringResource(R.string.view_mode_treemap_short)
    }
}

@Composable
private fun viewModeFullLabel(mode: ViewMode): String {
    return when (mode) {
        ViewMode.DETAILED_LIST -> stringResource(R.string.view_mode_detailed)
        ViewMode.COMPACT_LIST -> stringResource(R.string.view_mode_compact)
        ViewMode.GRID -> stringResource(R.string.view_mode_grid)
        ViewMode.TREEMAP -> stringResource(R.string.view_mode_treemap)
    }
}

@Composable
private fun sortOptionLabel(option: SortOption): String {
    return when (option) {
        SortOption.SIZE_DESC -> stringResource(R.string.sort_size_desc)
        SortOption.SIZE_ASC -> stringResource(R.string.sort_size_asc)
        SortOption.NAME_ASC -> stringResource(R.string.sort_name_asc)
        SortOption.DATE_DESC -> stringResource(R.string.sort_date_desc)
        SortOption.FILE_COUNT_DESC -> stringResource(R.string.sort_file_count_desc)
    }
}
