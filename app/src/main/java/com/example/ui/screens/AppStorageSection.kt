package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.domain.model.AppStorageEntry
import com.example.domain.util.Formatters
import com.example.ui.components.BarSegment
import com.example.ui.components.CategoryColorDot
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.NeutralCard
import com.example.ui.components.SegmentedStorageBar
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricMediumStyle
import com.example.ui.theme.MonoMetricSmallStyle
import com.example.ui.theme.MonoPathStyle

@Composable
fun AppStorageSection(
    hasUsageStatsPermission: Boolean,
    isLoadingApps: Boolean,
    entries: List<AppStorageEntry>,
    onGrantUsageAccessClick: () -> Unit,
    onRefreshAppsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!hasUsageStatsPermission) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            NeutralCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apps_permission_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.apps_permission_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(R.string.apps_permission_explanation),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onGrantUsageAccessClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("grant_usage_stats_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(text = stringResource(R.string.action_grant_usage_access))
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        return
    }

    if (isLoadingApps) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(strokeWidth = 3.dp)
                Text(
                    text = "Consultando StorageStatsManager…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    if (entries.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Outlined.Apps,
            title = "Nenhum aplicativo retornado",
            subtitle = "Toque em atualizar ou verifique se o acesso de uso foi mantido ativo nas configurações.",
            modifier = modifier
        )
        return
    }

    val palette = LocalCategoryPalette.current
    val totalAllApps = remember(entries) { entries.sumOf { it.totalBytes } }
    val totalBinary = remember(entries) { entries.sumOf { it.appBytes } }
    val totalData = remember(entries) { entries.sumOf { it.dataBytes } }
    val totalCache = remember(entries) { entries.sumOf { it.cacheBytes } }
    val maxAppSize = entries.firstOrNull()?.totalBytes?.coerceAtLeast(1L) ?: 1L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("apps_storage_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "apps_summary_card") {
            NeutralCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${entries.size} aplicativos analisados",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = Formatters.formatBytes(totalAllApps),
                                style = MonoMetricMediumStyle,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onRefreshAppsClick,
                            modifier = Modifier.testTag("refresh_apps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.action_refresh_apps)
                            )
                        }
                    }

                    if (totalAllApps > 0L) {
                        SegmentedStorageBar(
                            segments = listOf(
                                BarSegment(totalBinary.toFloat() / totalAllApps.toFloat(), palette.appBinaryBar),
                                BarSegment(totalData.toFloat() / totalAllApps.toFloat(), palette.appDataBar),
                                BarSegment(totalCache.toFloat() / totalAllApps.toFloat(), palette.appCacheBar)
                            ),
                            height = 10.dp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppLegendStat(
                            color = palette.appBinaryBar,
                            label = stringResource(R.string.apps_col_app),
                            value = Formatters.formatBytes(totalBinary)
                        )
                        AppLegendStat(
                            color = palette.appDataBar,
                            label = stringResource(R.string.apps_col_data),
                            value = Formatters.formatBytes(totalData)
                        )
                        AppLegendStat(
                            color = palette.appCacheBar,
                            label = stringResource(R.string.apps_col_cache),
                            value = Formatters.formatBytes(totalCache)
                        )
                    }
                }
            }
        }

        items(entries, key = { it.packageName }) { app ->
            NeutralCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
                                style = MonoPathStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = Formatters.formatBytes(app.totalBytes),
                            style = MonoMetricMediumStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (app.totalBytes > 0L) {
                        val scale = (app.totalBytes.toFloat() / maxAppSize.toFloat()).coerceIn(0.06f, 1f)
                        Box(modifier = Modifier.fillMaxWidth(scale)) {
                            SegmentedStorageBar(
                                segments = listOf(
                                    BarSegment(app.appBytes.toFloat() / app.totalBytes.toFloat(), palette.appBinaryBar),
                                    BarSegment(app.dataBytes.toFloat() / app.totalBytes.toFloat(), palette.appDataBar),
                                    BarSegment(app.cacheBytes.toFloat() / app.totalBytes.toFloat(), palette.appCacheBar)
                                ),
                                height = 6.dp
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AppMetricChip(
                            label = stringResource(R.string.apps_col_app),
                            value = Formatters.formatBytes(app.appBytes)
                        )
                        AppMetricChip(
                            label = stringResource(R.string.apps_col_data),
                            value = Formatters.formatBytes(app.dataBytes)
                        )
                        AppMetricChip(
                            label = stringResource(R.string.apps_col_cache),
                            value = Formatters.formatBytes(app.cacheBytes)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun AppLegendStat(
    color: androidx.compose.ui.graphics.Color,
    label: String,
    value: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CategoryColorDot(color = color, size = 8.dp)
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoMetricSmallStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AppMetricChip(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricSmallStyle,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
