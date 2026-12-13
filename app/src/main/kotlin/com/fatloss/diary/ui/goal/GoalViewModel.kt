package com.fatloss.diary.ui.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.domain.model.Goal
import com.fatloss.diary.domain.model.GoalProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class GoalDraft(
    val startWeightText: String = "",
    val goalWeightText: String = "",
    val targetDate: LocalDate? = null,
    val error: String? = null,
)

class GoalViewModel(
    private val diary: DiaryRepository,
    private val goals: GoalRepository,
) : ViewModel() {

    private val _draft = MutableStateFlow(GoalDraft())
    val draft: StateFlow<GoalDraft> = _draft.asStateFlow()

    val goal: StateFlow<Goal?> = goals.goal

    val progress: StateFlow<GoalProgress?> =
        combine(goals.goal, diary.days) { goal, days ->
            if (goal == null) return@combine null
            val current = days.values
                .filter { it.weightKg != null }
                .maxByOrNull { it.date }
                ?.weightKg
            GoalProgress(goal = goal, currentWeightKg = current, today = LocalDate.now())
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        viewModelScope.launch {
            diary.ensureLoaded()
            goals.ensureLoaded()
            goals.goal.value?.let { prefill(it) }
        }
    }

    /** 打开编辑：已有目标就填进去，没有就按最近体重给个合理默认。 */
    fun startEditing() {
        val existing = goals.goal.value
        if (existing != null) {
            prefill(existing)
            return
        }
        val base = diary.days.value.values
            .filter { it.weightKg != null }
            .maxByOrNull { it.date }
            ?.weightKg
        _draft.value = GoalDraft(
            startWeightText = base?.let { format(it) } ?: "",
            goalWeightText = base?.let { format((it - 5.0).coerceAtLeast(20.0)) } ?: "",
            targetDate = LocalDate.now().plusDays(90),
            error = null,
        )
    }

    private fun prefill(goal: Goal) {
        _draft.value = GoalDraft(
            startWeightText = format(goal.startWeightKg),
            goalWeightText = format(goal.goalWeightKg),
            targetDate = goal.targetDate,
            error = null,
        )
    }

    fun setStartWeight(text: String) {
        _draft.value = _draft.value.copy(startWeightText = sanitize(text), error = null)
    }

    fun setGoalWeight(text: String) {
        _draft.value = _draft.value.copy(goalWeightText = sanitize(text), error = null)
    }

    fun setTargetDate(date: LocalDate) {
        _draft.value = _draft.value.copy(targetDate = date, error = null)
    }

    fun save() {
        val draft = _draft.value
        val start = draft.startWeightText.toDoubleOrNull()
        val goalWeight = draft.goalWeightText.toDoubleOrNull()
        val targetDate = draft.targetDate

        val error = when {
            start == null || start !in 20.0..300.0 -> "起始体重请填 20–300 之间的数字"
            goalWeight == null || goalWeight !in 20.0..300.0 -> "目标体重请填 20–300 之间的数字"
            targetDate == null -> "还没选目标日期"
            goalWeight >= start -> "目标体重必须小于起始体重"
            !targetDate.isAfter(LocalDate.now()) -> "目标日期要晚于今天"
            else -> null
        }
        if (error != null) {
            _draft.value = draft.copy(error = error)
            return
        }

        viewModelScope.launch {
            goals.save(
                Goal(
                    startWeightKg = roundToTenth(start!!),
                    goalWeightKg = roundToTenth(goalWeight!!),
                    startDate = LocalDate.now(),
                    targetDate = targetDate!!,
                )
            )
            _draft.value = _draft.value.copy(error = null)
        }
    }

    private fun roundToTenth(value: Double): Double = Math.round(value * 10.0) / 10.0

    private fun sanitize(text: String): String =
        text.filter { it.isDigit() || it == '.' }.take(5)

    private fun format(value: Double): String =
        if (value == value.toLong().toDouble()) value.toLong().toString()
        else String.format("%.1f", value)
}
