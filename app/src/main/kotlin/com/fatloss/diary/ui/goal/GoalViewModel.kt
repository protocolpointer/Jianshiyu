package com.fatloss.diary.ui.goal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.Goal
import com.fatloss.diary.domain.model.GoalProgress
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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
    private val profiles: ProfileRepository,
) : ViewModel() {

    private val _draft = MutableStateFlow(GoalDraft())
    val draft: StateFlow<GoalDraft> = _draft.asStateFlow()

    val goal: StateFlow<Goal?> = goals.goal

    val unit: StateFlow<WeightUnit> = profiles.profile
        .map { it.unit }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUnit.KG)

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
            profiles.ensureLoaded()
            goals.ensureLoaded()
            goals.goal.value?.let { prefill(it) }
        }
        // 换单位时把表单里的数字一起换算，否则 78.3 会被当成 78.3 斤
        var lastUnit = profiles.profile.value.unit
        viewModelScope.launch {
            profiles.profile.collect { profile ->
                if (profile.unit != lastUnit) {
                    lastUnit = profile.unit
                    goals.goal.value?.let { prefill(it) }
                }
            }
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
        val unit = profiles.profile.value.unit
        _draft.value = GoalDraft(
            startWeightText = base?.let { display(unit, it) } ?: "",
            goalWeightText = base?.let { display(unit, (it - 5.0).coerceAtLeast(20.0)) } ?: "",
            targetDate = LocalDate.now().plusDays(90),
            error = null,
        )
    }

    private fun prefill(goal: Goal) {
        val unit = profiles.profile.value.unit
        _draft.value = GoalDraft(
            startWeightText = display(unit, goal.startWeightKg),
            goalWeightText = display(unit, goal.goalWeightKg),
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

    fun save(onSaved: () -> Unit = {}) {
        val draft = _draft.value
        val unit = profiles.profile.value.unit
        val start = draft.startWeightText.toDoubleOrNull()?.let { unit.toKg(it) }
        val goalWeight = draft.goalWeightText.toDoubleOrNull()?.let { unit.toKg(it) }
        val targetDate = draft.targetDate

        val error = when {
            start == null || start !in 20.0..300.0 ->
                "起始体重请填 ${display(unit, 20.0)}–${display(unit, 300.0)} ${unit.label}"
            goalWeight == null || goalWeight !in 20.0..300.0 ->
                "目标体重请填 ${display(unit, 20.0)}–${display(unit, 300.0)} ${unit.label}"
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
            // 已有目标时保留原来的起始日期：否则每保存一次，
            // 时间进度条就会归零，看起来像刚重新开始。
            val existing = goals.goal.value
            goals.save(
                Goal(
                    startWeightKg = unit.roundForStorage(start!!),
                    goalWeightKg = unit.roundForStorage(goalWeight!!),
                    startDate = existing?.startDate ?: LocalDate.now(),
                    targetDate = targetDate!!,
                )
            )
            _draft.value = _draft.value.copy(error = null)
            onSaved()
        }
    }

    private fun display(unit: WeightUnit, kg: Double): String = "%.1f".format(unit.fromKg(kg))

    private fun sanitize(text: String): String =
        text.filter { it.isDigit() || it == '.' }.take(6)
}
