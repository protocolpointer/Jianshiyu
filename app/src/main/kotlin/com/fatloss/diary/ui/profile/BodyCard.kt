package com.fatloss.diary.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.HorizontalDivider
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Energy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fatloss.diary.domain.model.BmiCategory
import com.fatloss.diary.domain.model.Sex
import com.fatloss.diary.domain.model.WeightUnit

private val underweightColor = Color(0xFF5B9BD5)
private val normalColor = Color(0xFF4CAF7D)
private val overweightColor = Color(0xFFE0A32E)
private val obeseColor = Color(0xFFD9534F)

private fun BmiCategory.color(): Color = when (this) {
    BmiCategory.UNDERWEIGHT -> underweightColor
    BmiCategory.NORMAL -> normalColor
    BmiCategory.OVERWEIGHT -> overweightColor
    BmiCategory.OBESE -> obeseColor
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyCard(
    state: ProfileUiState,
    onHeightChange: (String) -> Unit,
    onAgeChange: (String) -> Unit,
    onSexChange: (Sex) -> Unit,
    onActivityChange: (ActivityLevel) -> Unit,
    onUnitChange: (WeightUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("身体数据", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WeightUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = state.unit == unit,
                            onClick = { onUnitChange(unit) },
                            label = { Text(unit.label) },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = state.heightText,
                    onValueChange = onHeightChange,
                    label = { Text("身高") },
                    suffix = { Text("cm") },
                    singleLine = true,
                    isError = state.heightError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(160.dp),
                )
                val bmi = state.bmi
                if (bmi != null) {
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = bmi.text,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "  BMI",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = bmi.category.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = bmi.category.color(),
                        )
                    }
                } else {
                    Text(
                        text = if (state.currentWeightKg == null) "记录体重后计算 BMI" else "填身高后计算 BMI",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            state.heightError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Sex.entries.forEach { option ->
                    FilterChip(
                        selected = state.sex == option,
                        onClick = { onSexChange(option) },
                        label = { Text(option.label) },
                    )
                }
                OutlinedTextField(
                    value = state.ageText,
                    onValueChange = onAgeChange,
                    label = { Text("年龄") },
                    suffix = { Text("岁") },
                    singleLine = true,
                    isError = state.ageError != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(130.dp),
                )
            }

            state.ageError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }


            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("活动水平", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = state.activityLevel == level,
                        onClick = { onActivityChange(level) },
                        label = { Text("${level.label} ${level.factor}") },
                    )
                }
            }
            state.activityLevel?.let { level ->
                Text(
                    text = level.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // 两个关键数字放大展示，一眼能看到
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                EnergyStat(
                    label = "基础代谢",
                    value = state.bmrKcal,
                    modifier = Modifier.weight(1f),
                )
                EnergyStat(
                    label = "每日总消耗",
                    value = state.tdeeKcal,
                    modifier = Modifier.weight(1f),
                )
            }

            if (state.bmrKcal != null) {
                // 明确写出这两个数字是按哪一天的体重算的
                Text(
                    text = "按最新体重（${weightBasis(state)}）估算 · Mifflin-St Jeor，误差约 ±10%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                state.cutTargetKcal?.let { target ->
                    Text(
                        text = "减脂建议摄入 ≈ $target 大卡/天（缺口 ${Energy.DEFAULT_DEFICIT}）",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Text(
                    text = "填好身高、性别、年龄后显示基础代谢",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (state.bmi != null) {
                BmiScale(active = state.bmi.category)
                Text(
                    text = "中国成人标准：<18.5 偏瘦 · 18.5–23.9 正常 · 24–27.9 超重 · ≥28 肥胖",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            state.goalBmi?.let { goalBmi ->
                Text(
                    text = "目标体重对应 BMI ${goalBmi.text}（${goalBmi.category.label}）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 四段色带，当前所处区间高亮。 */
@Composable
private fun BmiScale(active: BmiCategory) {
    val segments = listOf(
        Triple(BmiCategory.UNDERWEIGHT, 4.5f, underweightColor),
        Triple(BmiCategory.NORMAL, 5.5f, normalColor),
        Triple(BmiCategory.OVERWEIGHT, 4f, overweightColor),
        Triple(BmiCategory.OBESE, 4f, obeseColor),
    )
    Row(modifier = Modifier.fillMaxWidth().height(10.dp)) {
        segments.forEachIndexed { index, (category, weight, color) ->
            Box(
                modifier = Modifier
                    .weight(weight)
                    .height(10.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = if (index == 0) 5.dp else 0.dp,
                            bottomStart = if (index == 0) 5.dp else 0.dp,
                            topEnd = if (index == segments.lastIndex) 5.dp else 0.dp,
                            bottomEnd = if (index == segments.lastIndex) 5.dp else 0.dp,
                        )
                    )
                    .background(color = if (category == active) color else color.copy(alpha = 0.22f)),
            )
        }
    }
}
/** 身体数据里的关键数字块：标签 + 大号数值。 */
@Composable
private fun EnergyStat(label: String, value: Int?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value?.toString() ?: "—",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (value != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Text(
                    text = " 大卡/天",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
        }
    }
}
private val monthDayFormatter = java.time.format.DateTimeFormatter.ofPattern("M月d日")

/** 「12月13日 163.0 斤」；没有体重记录时给个明确说法。 */
private fun weightBasis(state: ProfileUiState): String {
    val weight = state.currentWeightKg ?: return "还没有体重记录"
    val text = "${state.unit.format(weight)} ${state.unit.label}"
    val date = state.currentWeightDate ?: return text
    return "${monthDayFormatter.format(date)} $text"
}