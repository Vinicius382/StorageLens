package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.util.Formatters
import com.example.ui.theme.LocalCategoryPalette
import com.example.ui.theme.MonoMetricSmallStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class TreemapEntry(
    val id: String,
    val label: String,
    val sizeBytes: Long,
    val color: Color,
    val onClick: () -> Unit
)

private data class TreemapRect(
    val entry: TreemapEntry,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

/**
 * Mapa visual proporcional (Squarified Treemap) em Jetpack Compose puro.
 * Agrupa itens minúsculos da cauda em "Demais itens" para preservar legibilidade e toque confortável.
 */
@Composable
fun SquarifiedTreemapView(
    entries: List<TreemapEntry>,
    totalReferenceBytes: Long,
    onOtherItemsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val otherLabel = stringResource(R.string.treemap_other_items)
    val otherColor = LocalCategoryPalette.current.other

    val consolidatedEntries = remember(entries, otherLabel, otherColor) {
        val positive = entries.filter { it.sizeBytes > 0L }.sortedByDescending { it.sizeBytes }
        if (positive.isEmpty()) return@remember emptyList()

        val sumPositive = positive.sumOf { it.sizeBytes }.coerceAtLeast(1L)
        val main = mutableListOf<TreemapEntry>()
        val tail = mutableListOf<TreemapEntry>()

        positive.forEachIndexed { index, item ->
            val share = item.sizeBytes.toDouble() / sumPositive.toDouble()
            if (index < 18 && (index < 6 || share >= 0.014)) {
                main.add(item)
            } else {
                tail.add(item)
            }
        }

        if (tail.size == 1) {
            main.add(tail.first())
        } else if (tail.size > 1) {
            val tailBytes = tail.sumOf { it.sizeBytes }
            main.add(
                TreemapEntry(
                    id = "__treemap_tail__",
                    label = "$otherLabel (${tail.size})",
                    sizeBytes = tailBytes,
                    color = otherColor,
                    onClick = onOtherItemsClick
                )
            )
        }
        main
    }

    if (consolidatedEntries.isEmpty()) {
        return
    }

    val denom = totalReferenceBytes.coerceAtLeast(
        consolidatedEntries.sumOf { it.sizeBytes }.coerceAtLeast(1L)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("treemap_view"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            val rects = remember(consolidatedEntries, widthPx, heightPx) {
                computeSquarifiedTreemap(consolidatedEntries, widthPx, heightPx)
            }

            Box(modifier = Modifier.fillMaxSize()) {
                rects.forEach { rect ->
                    val gapPx = with(density) { 2.5.dp.toPx() }
                    val tileW = (rect.width - gapPx).coerceAtLeast(0f)
                    val tileH = (rect.height - gapPx).coerceAtLeast(0f)
                    val tileWDp = with(density) { tileW.toDp() }
                    val tileHDp = with(density) { tileH.toDp() }

                    if (tileWDp >= 12.dp && tileHDp >= 12.dp) {
                        val isLarge = tileWDp >= 110.dp && tileHDp >= 68.dp
                        val isMedium = tileWDp >= 64.dp && tileHDp >= 44.dp

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = rect.entry.color.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, rect.entry.color.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (rect.x + gapPx / 2f).roundToInt(),
                                        y = (rect.y + gapPx / 2f).roundToInt()
                                    )
                                }
                                .size(width = tileWDp, height = tileHDp)
                                .clickable(onClick = rect.entry.onClick)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (isMedium) {
                                    Text(
                                        text = rect.entry.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = if (isLarge) 2 else 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Column {
                                        Text(
                                            text = Formatters.formatBytes(rect.entry.sizeBytes),
                                            style = MonoMetricSmallStyle,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isLarge) {
                                            Text(
                                                text = Formatters.formatPercent(rect.entry.sizeBytes, denom),
                                                style = MonoMetricSmallStyle,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                } else if (tileWDp >= 36.dp && tileHDp >= 24.dp) {
                                    Text(
                                        text = Formatters.formatBytes(rect.entry.sizeBytes),
                                        style = MonoMetricSmallStyle,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun computeSquarifiedTreemap(
    entries: List<TreemapEntry>,
    width: Float,
    height: Float
): List<TreemapRect> {
    if (entries.isEmpty() || width <= 1f || height <= 1f) return emptyList()

    val totalValue = entries.sumOf { it.sizeBytes }.toDouble()
    if (totalValue <= 0.0) return emptyList()

    val totalArea = width.toDouble() * height.toDouble()
    val areas = entries.map { (it.sizeBytes.toDouble() / totalValue) * totalArea }

    val result = mutableListOf<TreemapRect>()
    var rx = 0.0
    var ry = 0.0
    var rw = width.toDouble()
    var rh = height.toDouble()

    var index = 0
    while (index < entries.size && rw > 0.5 && rh > 0.5) {
        val rowIndices = mutableListOf<Int>()
        val shortSide = min(rw, rh)

        rowIndices.add(index)
        var currentWorst = worstAspectRatio(rowIndices.map { areas[it] }, shortSide)
        index++

        while (index < entries.size) {
            val candidate = rowIndices.map { areas[it] } + areas[index]
            val candidateWorst = worstAspectRatio(candidate, shortSide)
            if (candidateWorst <= currentWorst) {
                rowIndices.add(index)
                currentWorst = candidateWorst
                index++
            } else {
                break
            }
        }

        val rowAreaSum = rowIndices.sumOf { areas[it] }
        if (rw >= rh) {
            // Faixa vertical à esquerda
            val stripWidth = (rowAreaSum / rh).coerceAtMost(rw)
            var curY = ry
            for (i in rowIndices) {
                val itemHeight = if (stripWidth > 0.0) (areas[i] / stripWidth).coerceAtMost(ry + rh - curY) else 0.0
                result.add(
                    TreemapRect(
                        entry = entries[i],
                        x = rx.toFloat(),
                        y = curY.toFloat(),
                        width = stripWidth.toFloat(),
                        height = itemHeight.toFloat()
                    )
                )
                curY += itemHeight
            }
            rx += stripWidth
            rw -= stripWidth
        } else {
            // Faixa horizontal no topo
            val stripHeight = (rowAreaSum / rw).coerceAtMost(rh)
            var curX = rx
            for (i in rowIndices) {
                val itemWidth = if (stripHeight > 0.0) (areas[i] / stripHeight).coerceAtMost(rx + rw - curX) else 0.0
                result.add(
                    TreemapRect(
                        entry = entries[i],
                        x = curX.toFloat(),
                        y = ry.toFloat(),
                        width = itemWidth.toFloat(),
                        height = stripHeight.toFloat()
                    )
                )
                curX += itemWidth
            }
            ry += stripHeight
            rh -= stripHeight
        }
    }

    return result
}

private fun worstAspectRatio(rowAreas: List<Double>, sideLength: Double): Double {
    if (rowAreas.isEmpty() || sideLength <= 0.0) return Double.MAX_VALUE
    val sum = rowAreas.sum()
    if (sum <= 0.0) return Double.MAX_VALUE
    val maxArea = rowAreas.max()
    val minArea = rowAreas.min().coerceAtLeast(1e-6)
    val s2 = sideLength * sideLength
    val sum2 = sum * sum
    return max((s2 * maxArea) / sum2, sum2 / (s2 * minArea))
}
