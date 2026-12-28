package com.fatloss.diary.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Bmr
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.Energy
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/**
 * 记录列表的一行：原始记录 + 当天估算的总消耗与热量缺口。
 *
 * 总消耗用「当天为止最近的体重」推算，而不是拿今天的体重去套几个月前，
 * 否则早期数据会算出一个偏低的缺口。
 */
data class HistoryItem(
    val day: DiaryDay,
    val tdeeKcal: Int?,
    /** 今日总消耗 = 活动消耗 + 锻炼消耗。 */
    val burnedKcal: Int? = null,
    /** 总消耗 − 摄入；只在当天记了热量时才有意义。 */
    val deficitKcal: Int?,
    /** 数据可疑时的一句提示，正常为 null。 */
    val note: String? = null,
)

data class HistoryUiState(
    val items: List<HistoryItem> = emptyList(),
    val totalDays: Int = 0,
    val thisWeek: Int = 0,
    val streak: Int = 0,
    val unit: WeightUnit = WeightUnit.KG,
    val weekSummary: WeeklySummary = WeeklySummary(weekStart = weekStartOf(LocalDate.now())),
    val currentWeekStart: LocalDate = weekStartOf(LocalDate.now()),
    val canGoPreviousWeek: Boolean = false,
    val canGoNextWeek: Boolean = false,
    val weightTrend: WeightTrend = WeightTrend(
        range = TrendRange.MONTH,
        startDate = LocalDate.now(),
        endDate = LocalDate.now(),
        points = emptyList(),
    ),
)

private fun intakeNote(day: DiaryDay, intake: Int): String? = when {
    intake in 1 until LOW_INTAKE_KCAL -> "摄入偏低，可能没记全"
    intake == 0 && (day.breakfast.isNotBlank() || day.lunch.isNotBlank() ||
        day.dinner.isNotBlank() || day.snack.isNotBlank()) -> "没记热量，缺口未计入"
    else -> null
}

class HistoryViewModel(
    repo: DiaryRepository,
    profiles: ProfileRepository,
) : ViewModel() {

    /** 记录页顶部周汇总当前选中的周（周一）。 */
    private val selectedWeekStart = MutableStateFlow(weekStartOf(LocalDate.now()))

    /** 体重折线图当前的时间范围。 */
    private val selectedTrendRange = MutableStateFlow(TrendRange.MONTH)

    val state: StateFlow<HistoryUiState> = combine(
        repo.days,
        profiles.profile,
        selectedWeekStart,
        selectedTrendRange,
    ) { snapshot, profile, weekStart, trendRange ->
        val filled = snapshot.values.filter { it.hasContent }.sortedBy { it.date }

        // 逐日推进「最近的体重」，给每天算当天的总消耗
        var lastKnownWeight: Double? = null
        var lastKnownLevel: ActivityLevel? = profile.activityLevel
        val items = filled.map { day ->
            if (day.weightKg != null) lastKnownWeight = day.weightKg
            // 活动水平也是逐日沿用：那天设过就用那天的，否则用之前最近一次
            day.activityLevel?.let { lastKnownLevel = it }
            val bmr = Bmr.of(lastKnownWeight, profile.heightCm, profile.age, profile.sex)
            val tdee = Energy.tdee(bmr, lastKnownLevel)
            val burned = Energy.burned(tdee, day.exerciseBurn)
            val intake = day.totalKcal
            HistoryItem(
                day = day,
                tdeeKcal = tdee,
                burnedKcal = burned,
                // 没记热量就不给缺口，否则会显示一个「整天没吃」的假缺口
                deficitKcal = if (burned != null && intake > 0) burned - intake else null,
                note = intakeNote(day, intake),
            )
        }.sortedByDescending { it.day.date }

        val byDate = filled.associateBy { it.date }
        val today = LocalDate.now()
        val currentWeekStart = weekStartOf(today)
        val earliestWeekStart = filled.firstOrNull()?.let { weekStartOf(it.date) }

        var streak = 0
        var cursor = LocalDate.now()
        if (byDate[cursor] == null) cursor = cursor.minusDays(1)
        while (byDate[cursor] != null) {
            streak++
            cursor = cursor.minusDays(1)
        }

        HistoryUiState(
            items = items,
            totalDays = filled.size,
            thisWeek = filled.count { !it.date.isBefore(currentWeekStart) },
            streak = streak,
            unit = profile.unit,
            weekSummary = summarizeWeek(items, weekStart),
            currentWeekStart = currentWeekStart,
            canGoPreviousWeek = earliestWeekStart != null && weekStart.isAfter(earliestWeekStart),
            canGoNextWeek = weekStart.isBefore(currentWeekStart),
            weightTrend = buildWeightTrend(filled, trendRange, today),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )

    fun previousWeek() {
        selectedWeekStart.update { it.minusWeeks(1) }
    }

    fun nextWeek() {
        val currentWeekStart = weekStartOf(LocalDate.now())
        selectedWeekStart.update { if (it.isBefore(currentWeekStart)) it.plusWeeks(1) else it }
    }

    fun selectTrendRange(range: TrendRange) {
        selectedTrendRange.value = range
    }
}
