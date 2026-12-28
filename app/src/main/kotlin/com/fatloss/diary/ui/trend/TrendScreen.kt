package com.fatloss.diary.ui.trend

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fatloss.diary.domain.model.WeightUnit
import com.fatloss.diary.ui.common.formatWeightChange
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max

private val detailDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)

@Composable
fun TrendScreen(
    viewModel: TrendViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        WeightTrendCard(
            trend = state.trend,
            unit = state.unit,
            selectedDate = state.selectedDetail?.date,
            onRangeChange = viewModel::selectRange,
            onPointSelected = viewModel::selectPoint,
        )

        val detail = state.selectedDetail
        if (detail != null) {
            WeightPointDetailCard(
                detail = detail,
                unit = state.unit,
                onClose = { viewModel.selectPoint(null) },
            )
        } else if (state.trend.points.size >= 2) {
            Text(
                text = "点击折线上的圆点查看称重详情，点空白处收起",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun WeightTrendCard(
    trend: WeightTrend,
    unit: WeightUnit,
    selectedDate: LocalDate?,
    onRangeChange: (TrendRange) -> Unit,
    onPointSelected: (LocalDate?) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "体重趋势",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TrendRange.entries.forEach { range ->
                        FilterChip(
                            selected = trend.range == range,
                            onClick = { onRangeChange(range) },
                            label = {
                                Text(range.label, style = MaterialTheme.typography.labelMedium)
                            },
                        )
                    }
                }
            }

            if (trend.points.size < 2) {
                Text(
                    text = when {
                        trend.points.isEmpty() && trend.range.days != null ->
                            "最近 ${trend.range.days} 天还没有称重记录"
                        trend.points.isEmpty() -> "还没有称重记录"
                        else -> "这个范围内只有 1 次称重，至少需要 2 次才能画出趋势"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                WeightLineChart(
                    trend = trend,
                    unit = unit,
                    selectedDate = selectedDate,
                    onPointSelected = onPointSelected,
                )
                Text(
                    text = "共 ${trend.points.size} 次称重 · 区间变化 ${formatWeightChange(trend.changeKg, unit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeightLineChart(
    trend: WeightTrend,
    unit: WeightUnit,
    selectedDate: LocalDate?,
    onPointSelected: (LocalDate?) -> Unit,
) {
    val yRange = chartYRange(trend, unit)
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val currentOnPointSelected by rememberUpdatedState(onPointSelected)
    val today = LocalDate.now()

    Row(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.height(160.dp).padding(end = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            AxisLabel(formatAxisValue(yRange.max))
            AxisLabel(formatAxisValue((yRange.max + yRange.min) / 2.0))
            AxisLabel(formatAxisValue(yRange.min))
        }
        Column(modifier = Modifier.weight(1f)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .pointerInput(trend, unit) {
                        val area = Size(size.width.toFloat(), size.height.toFloat())
                        detectTapGestures { tap ->
                            val nodes = chartNodes(trend, unit, area, 4.dp.toPx())
                            val nearest = nodes.minByOrNull { (it.center - tap).getDistance() }
                            if (nearest != null && (nearest.center - tap).getDistance() <= 24.dp.toPx()) {
                                currentOnPointSelected(nearest.point.date)
                            } else {
                                currentOnPointSelected(null)
                            }
                        }
                    },
            ) {
                val inset = 4.dp.toPx()
                val left = inset
                val right = size.width - inset
                val top = inset
                val bottom = size.height - inset
                val middle = (top + bottom) / 2f
                drawLine(gridColor, Offset(left, top), Offset(right, top), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(left, middle), Offset(right, middle), strokeWidth = 1.dp.toPx())
                drawLine(gridColor, Offset(left, bottom), Offset(right, bottom), strokeWidth = 1.dp.toPx())

                val nodes = chartNodes(trend, unit, size, inset)
                val path = Path()
                nodes.forEachIndexed { index, node ->
                    if (index == 0) path.moveTo(node.center.x, node.center.y)
                    else path.lineTo(node.center.x, node.center.y)
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                val dotRadius = if (nodes.size <= 45) 3.dp.toPx() else 1.8.dp.toPx()
                nodes.forEach { node ->
                    if (node.point.date != selectedDate) {
                        drawCircle(color = lineColor, radius = dotRadius, center = node.center)
                    }
                }
                nodes.firstOrNull { it.point.date == selectedDate }?.let { selected ->
                    drawCircle(
                        color = lineColor.copy(alpha = 0.22f),
                        radius = 9.dp.toPx(),
                        center = selected.center,
                    )
                    drawCircle(
                        color = lineColor,
                        radius = 4.5.dp.toPx(),
                        center = selected.center,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                AxisLabel(axisDateLabel(trend.startDate, today))
                AxisLabel(axisDateLabel(trend.endDate, today))
            }
        }
    }
}

@Composable
private fun WeightPointDetailCard(
    detail: WeightPointDetail,
    unit: WeightUnit,
    onClose: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "称重详情",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${detailDateFormatter.format(detail.date)} · ${weekdayLabel(detail.date.dayOfWeek)}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                TextButton(onClick = onClose) { Text("收起") }
            }
            DetailRow("体重", unit.formatWithUnit(detail.weightKg))
            DetailRow("称重时间", detail.weightTime ?: "未记录")
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "当天备注",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = detail.note.ifBlank { "未记录" },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AxisLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private data class ChartYRange(val min: Double, val max: Double)

private data class ChartNode(val point: WeightTrendPoint, val center: Offset)

private fun chartYRange(trend: WeightTrend, unit: WeightUnit): ChartYRange {
    val values = trend.points.map { unit.fromKg(it.weightKg) }
    val minWeight = values.minOrNull() ?: 0.0
    val maxWeight = values.maxOrNull() ?: 0.0
    val rawSpan = maxWeight - minWeight
    val padding = if (rawSpan < 0.05) 0.5 else max(rawSpan * 0.15, 0.1)
    return ChartYRange(minWeight - padding, maxWeight + padding)
}

private fun chartNodes(
    trend: WeightTrend,
    unit: WeightUnit,
    area: Size,
    inset: Float,
): List<ChartNode> {
    val yRange = chartYRange(trend, unit)
    val left = inset
    val right = area.width - inset
    val top = inset
    val bottom = area.height - inset
    val startDay = trend.startDate.toEpochDay().toFloat()
    val endDay = trend.endDate.toEpochDay().toFloat()
    val daySpan = max(endDay - startDay, 1f)
    return trend.points.map { point ->
        val x = left + ((point.date.toEpochDay().toFloat() - startDay) / daySpan) * (right - left)
        val displayWeight = unit.fromKg(point.weightKg)
        val y = top + ((yRange.max - displayWeight) / (yRange.max - yRange.min)).toFloat() * (bottom - top)
        ChartNode(point = point, center = Offset(x, y))
    }
}

private fun formatAxisValue(value: Double): String = String.format(Locale.ROOT, "%.1f", value)

private fun axisDateLabel(date: LocalDate, today: LocalDate): String =
    if (date.year == today.year) {
        "${date.monthValue}月${date.dayOfMonth}日"
    } else {
        "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }

private fun weekdayLabel(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}
