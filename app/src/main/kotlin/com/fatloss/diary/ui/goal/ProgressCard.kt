package com.fatloss.diary.ui.goal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fatloss.diary.domain.model.GoalProgress
import com.fatloss.diary.domain.model.PaceStatus
import kotlin.math.roundToInt

private fun paceLabel(status: PaceStatus): String = when (status) {
    PaceStatus.ACHIEVED -> "目标已达成"
    PaceStatus.AHEAD -> "比计划快"
    PaceStatus.ON_TRACK -> "按计划进行"
    PaceStatus.BEHIND -> "落后于计划"
    PaceStatus.UNKNOWN -> "记录体重后才有进度"
}

/** 「我的」页顶部的完整进度卡：两条进度条并排对比。 */
@Composable
fun ProgressCard(progress: GoalProgress, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${fmt(progress.startWeightKg)} → ${fmt(progress.goalWeightKg)} kg",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (progress.remainingDays > 0) "还剩 ${progress.remainingDays} 天" else "已到期",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }

            Text(
                text = summaryLine(progress),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )

            BarRow(label = "时间", fraction = progress.timeFraction, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            BarRow(label = "减重", fraction = progress.weightFraction, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)

            Text(
                text = paceLabel(progress.status),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

private fun summaryLine(progress: GoalProgress): String {
    val current = progress.currentWeightKg ?: return "还没有体重记录"
    val lost = progress.lostKg ?: 0.0
    val total = progress.totalToLoseKg
    return if (progress.hasGained) {
        "当前 ${fmt(current)} kg · 比起始重了 ${fmt(-lost)} kg"
    } else {
        "当前 ${fmt(current)} kg · 已减 ${fmt(lost.coerceAtLeast(0.0))} / ${fmt(total)} kg"
    }
}

@Composable
private fun BarRow(label: String, fraction: Float, contentColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.weight(1f).height(8.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
        )
        Text(
            text = "${(fraction * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
        )
    }
}

/** 「今日」页底部的迷你进度，抬头就能看见。 */
@Composable
fun MiniProgress(progress: GoalProgress, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "目标进度",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = paceLabel(progress.status),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BarRow(label = "时间", fraction = progress.timeFraction, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
        BarRow(label = "减重", fraction = progress.weightFraction, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun fmt(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format("%.1f", value)
