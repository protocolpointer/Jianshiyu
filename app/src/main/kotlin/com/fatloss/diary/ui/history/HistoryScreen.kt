package com.fatloss.diary.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.WeightUnit
import com.fatloss.diary.ui.common.formatWeightChange
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val rowDateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.items.isEmpty()) {
        EmptyHistory(modifier)
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { StatsCard(state) }
        item {
            WeekSummaryCard(
                summary = state.weekSummary,
                unit = state.unit,
                isCurrentWeek = state.weekSummary.weekStart == state.currentWeekStart,
                canGoPrevious = state.canGoPreviousWeek,
                canGoNext = state.canGoNextWeek,
                onPrevious = viewModel::previousWeek,
                onNext = viewModel::nextWeek,
            )
        }
        item {
            Text(
                text = "消耗按当天体重和当天的活动水平估算；没单独设过的日子沿用之前最近一次",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        items(state.items, key = { it.day.date.toEpochDay() }) { item ->
            DayRow(
                item = item,
                unit = state.unit,
                onClick = { onOpenDay(item.day.date) },
            )
        }
    }
}

@Composable
private fun StatsCard(state: HistoryUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatItem("累计记录", "${state.totalDays} 天")
            StatItem("本周", "${state.thisWeek} 天")
            StatItem("连续", "${state.streak} 天")
        }
    }
}

@Composable
private fun WeekSummaryCard(
    summary: WeeklySummary,
    unit: WeightUnit,
    isCurrentWeek: Boolean,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val mutedColor = contentColor.copy(alpha = 0.65f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "周汇总",
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    modifier = Modifier.weight(1f),
                )
                if (isCurrentWeek) {
                    Text(
                        text = "本周",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onPrevious, enabled = canGoPrevious) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "上一周",
                        tint = if (canGoPrevious) contentColor else contentColor.copy(alpha = 0.3f),
                    )
                }
                Text(
                    text = weekRangeLabel(summary.weekStart, LocalDate.now()),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onNext, enabled = canGoNext) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "下一周",
                        tint = if (canGoNext) contentColor else contentColor.copy(alpha = 0.3f),
                    )
                }
            }

            if (summary.recordedDays == 0) {
                Text(
                    text = "这一周没有记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mutedColor,
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp, bottom = 8.dp, end = 8.dp),
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WeekStat("记录天数", "${summary.recordedDays} 天", Modifier.weight(1f))
                        WeekStat("称重天数", "${summary.weighedDays} 天", Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WeekStat(
                            label = "体重变化",
                            value = formatWeightChange(summary.weightChangeKg, unit),
                            hint = when {
                                summary.weighedDays == 0 -> "本周未称重"
                                summary.weighedDays == 1 -> "仅 1 次称重"
                                else -> "首次→末次"
                            },
                            modifier = Modifier.weight(1f),
                        )
                        WeekStat(
                            label = "平均摄入",
                            value = summary.averageIntakeKcal?.let { "$it 大卡" } ?: "—",
                            hint = if (summary.intakeDays > 0) {
                                "按 ${summary.intakeDays} 天已记热量"
                            } else {
                                "没有热量记录"
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WeekStat(
                            label = "平均缺口",
                            value = summary.averageDeficitKcal?.let { "$it 大卡" } ?: "—",
                            hint = when {
                                summary.averageDeficitKcal != null -> "按 ${summary.deficitDays} 天可计算"
                                summary.intakeDays > 0 -> "缺少身体资料或体重"
                                else -> "没有热量记录"
                            },
                            modifier = Modifier.weight(1f),
                        )
                        WeekStat(
                            label = "锻炼消耗",
                            value = "${summary.exerciseBurnKcal} 大卡",
                            hint = if (summary.exerciseDays > 0) {
                                "锻炼 ${summary.exerciseDays} 天"
                            } else {
                                "本周没有锻炼"
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (summary.lowIntakeDays > 0) {
                        Text(
                            text = "本周有 ${summary.lowIntakeDays} 天摄入偏低（可能没记全），平均值仅供参考",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
) {
    val contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    val mutedColor = contentColor.copy(alpha = 0.65f)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = mutedColor)
        Text(value, style = MaterialTheme.typography.titleMedium, color = contentColor)
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.labelSmall, color = mutedColor)
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

@Composable
private fun DayRow(item: HistoryItem, unit: WeightUnit, onClick: () -> Unit) {
    val day = item.day
    Card(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rowDateFormatter.format(day.date),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = day.weightKg?.let { "${unit.format(it)} ${unit.label}" } ?: "未称重",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (day.preview.isNotBlank()) {
                Text(
                    text = day.preview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item.deficitKcal?.let { deficit ->
                val burned = item.burnedKcal ?: item.tdeeKcal ?: 0
                val intake = day.totalKcal
                val accent = if (deficit >= 0) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.error
                }
                val muted = MaterialTheme.colorScheme.onSurfaceVariant
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = muted)) {
                            append("摄入 $intake · 消耗 $burned · ")
                        }
                        withStyle(SpanStyle(color = accent)) {
                            append(if (deficit >= 0) "缺口 $deficit" else "超出 ${-deficit}")
                        }
                        withStyle(SpanStyle(color = muted)) { append(" 大卡") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            item.note?.let { note ->
                Text(
                    text = "· $note",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyHistory(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("还没有记录", style = MaterialTheme.typography.titleMedium)
            Text(
                "回到「今日」，写下第一句就好",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
