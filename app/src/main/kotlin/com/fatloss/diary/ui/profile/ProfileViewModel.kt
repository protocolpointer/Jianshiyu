package com.fatloss.diary.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.Bmi
import com.fatloss.diary.domain.model.BmiResult
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
    val heightText: String = "",
    val unit: WeightUnit = WeightUnit.KG,
    val currentWeightKg: Double? = null,
    val bmi: BmiResult? = null,
    val goalBmi: BmiResult? = null,
    val heightError: String? = null,
)

class ProfileViewModel(
    diary: DiaryRepository,
    private val profiles: ProfileRepository,
    goals: GoalRepository,
) : ViewModel() {

    /** null 表示跟随已保存的身高；有值表示用户正在输入。 */
    private val heightDraft = MutableStateFlow<String?>(null)
    private val heightError = MutableStateFlow<String?>(null)
    private var saveJob: Job? = null

    val state: StateFlow<ProfileUiState> = combine(
        profiles.profile,
        diary.days,
        goals.goal,
        heightDraft,
        heightError,
    ) { profile, days, goal, draft, error ->
        val current = days.values
            .filter { it.weightKg != null }
            .maxByOrNull { it.date }
            ?.weightKg
        ProfileUiState(
            heightText = draft ?: profile.heightCm?.let { "%.0f".format(it) } ?: "",
            unit = profile.unit,
            currentWeightKg = current,
            bmi = Bmi.of(current, profile.heightCm),
            goalBmi = Bmi.of(goal?.goalWeightKg, profile.heightCm),
            heightError = error,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState(),
    )

    init {
        viewModelScope.launch {
            diary.ensureLoaded()
            profiles.ensureLoaded()
        }
    }

    fun setUnit(unit: WeightUnit) {
        viewModelScope.launch { profiles.setUnit(unit) }
    }

    fun setHeightText(text: String) {
        val filtered = text.filter { it.isDigit() }.take(3)
        heightDraft.value = filtered
        heightError.value = null
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(700)
            commitHeight(filtered)
        }
    }

    private suspend fun commitHeight(text: String) {
        if (text.isBlank()) {
            profiles.setHeight(null)
            heightDraft.value = null
            return
        }
        val value = text.toDoubleOrNull()
        if (!Bmi.isValidHeight(value)) {
            heightError.value = "身高请填 ${Bmi.MIN_HEIGHT_CM.toInt()}–${Bmi.MAX_HEIGHT_CM.toInt()} cm"
            return
        }
        profiles.setHeight(value)
        heightDraft.value = null
    }
}
