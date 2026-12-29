package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.InspectableItem
import com.example.domain.util.Formatters
import com.example.domain.util.formatDateTimeLocalized
import com.example.domain.util.formatExactBytesLocalized
import com.example.domain.util.formatFolderCountsLocalized
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailsBottomSheet(
    item: InspectableItem,
    onDismiss: () -> Unit,
    onCopyPath: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalCategoryPalette.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("item_details_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header com ícone, nome e selo Somente Leitura
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val iconTint = when (item) {
                    is InspectableItem.FileItem -> categoryColor(item.entry.category)
                    is InspectableItem.FolderItem -> palette.folderBar
                }
                val iconVector = when (item) {
                    is InspectableItem.FileItem -> categoryIcon(item.entry.category)
                    is InspectableItem.FolderItem -> Icons.Outlined.Folder
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                val displayTitle = when (item) {
                    is InspectableItem.FolderItem -> if (item.node.relativePath.isEmpty()) {
                        stringResource(R.string.dashboard_storage_title)
                    } else {
                        item.name
                    }
                    is InspectableItem.FileItem -> item.name
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.badge_read_only),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Caminho completo em caixa monoespaçada
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.details_label_path),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = item.fullPath,
                        style = MonoPathStyle,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Metadados detalhados
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailRow(
                    label = stringResource(R.string.details_label_size),
                    primaryValue = Formatters.formatBytes(item.sizeBytes),
                    secondaryValue = formatExactBytesLocalized(item.sizeBytes),
                    useMono = true
                )

                DetailRow(
                    label = stringResource(R.string.details_label_modified),
                    primaryValue = formatDateTimeLocalized(item.lastModifiedMillis),
                    useMono = true
                )

                when (item) {
                    is InspectableItem.FileItem -> {
                        val extText = if (item.entry.extension.isBlank()) {
                            stringResource(R.string.details_type_no_extension)
                        } else {
                            ".${item.entry.extension.uppercase()}"
                        }
                        DetailRow(
                            label = stringResource(R.string.details_label_type),
                            primaryValue = "${stringResource(item.entry.category.labelRes)} ($extText)",
                            useMono = false
                        )
                    }
                    is InspectableItem.FolderItem -> {
                        DetailRow(
                            label = stringResource(R.string.details_label_type),
                            primaryValue = stringResource(R.string.details_type_folder),
                            useMono = false
                        )
                        DetailRow(
                            label = stringResource(R.string.details_label_contents),
                            primaryValue = formatFolderCountsLocalized(
                                subfolders = item.node.totalSubfolderCount,
                                files = item.node.totalFileCount
                            ),
                            useMono = false
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.details_readonly_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Única ação de utilidade: Copiar caminho (zero exclusão/modificação)
            Button(
                onClick = { onCopyPath(item.fullPath) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("copy_path_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.action_copy_path))
            }
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    primaryValue: String,
    secondaryValue: String? = null,
    useMono: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = primaryValue,
                style = if (useMono) MonoMetricMediumStyle else MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (secondaryValue != null) {
                Text(
                    text = secondaryValue,
                    style = MonoMetricSmallStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
