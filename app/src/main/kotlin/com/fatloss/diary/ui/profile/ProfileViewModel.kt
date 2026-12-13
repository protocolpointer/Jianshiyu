package com.fatloss.diary.ui.profile

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.GoalRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.Bmi
import com.fatloss.diary.domain.model.BmiResult
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Bmr
import com.fatloss.diary.domain.model.Energy
import com.fatloss.diary.domain.model.Sex
import com.fatloss.diary.domain.model.WeightUnit
import com.fatloss.diary.reminder.ReminderScheduler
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
    /** 上面那个体重是哪一天的，用来标明「每日总消耗」是按哪天算的。 */
    val currentWeightDate: java.time.LocalDate? = null,
    val bmi: BmiResult? = null,
    val goalBmi: BmiResult? = null,
    val heightError: String? = null,
    val reminderEnabled: Boolean = false,
    val reminderText: String = "20:30",
    val reminderHour: Int = 20,
    val reminderMinute: Int = 30,
    val sex: Sex? = null,
    val ageText: String = "",
    /** 参考基础代谢（大卡）；资料不全时为 null。 */
    val bmrKcal: Int? = null,
    val activityLevel: ActivityLevel? = null,
    /** 每日总消耗（BMR × 活动系数）。 */
    val tdeeKcal: Int? = null,
    /** 减脂建议摄入（TDEE − 500）。 */
    val cutTargetKcal: Int? = null,
    val ageError: String? = null,
)

/** 正在输入、还没落库的草稿。null 表示跟随已保存的值。 */
private data class Drafts(
    val height: String? = null,
    val heightError: String? = null,
    val age: String? = null,
    val ageError: String? = null,
)

class ProfileViewModel(
    diary: DiaryRepository,
    private val profiles: ProfileRepository,
    goals: GoalRepository,
    private val appContext: Context,
) : ViewModel() {

    private val drafts = MutableStateFlow(Drafts())
    private var heightJob: Job? = null
    private var ageJob: Job? = null

    val state: StateFlow<ProfileUiState> = combine(
        profiles.profile,
        diary.days,
        goals.goal,
        drafts,
    ) { profile, days, goal, draft ->
        val latest = days.values
            .filter { it.weightKg != null }
            .maxByOrNull { it.date }
        val current = latest?.weightKg
        ProfileUiState(
            heightText = draft.height ?: profile.heightCm?.let { "%.0f".format(it) } ?: "",
            unit = profile.unit,
            currentWeightKg = current,
            currentWeightDate = latest?.date,
            bmi = Bmi.of(current, profile.heightCm),
            goalBmi = Bmi.of(goal?.goalWeightKg, profile.heightCm),
            heightError = draft.heightError,
            reminderEnabled = profile.reminderEnabled,
            reminderText = profile.reminderText,
            reminderHour = profile.reminderHour,
            reminderMinute = profile.reminderMinute,
            sex = profile.sex,
            ageText = draft.age ?: profile.age?.toString() ?: "",
            bmrKcal = Bmr.of(current, profile.heightCm, profile.age, profile.sex),
            activityLevel = profile.activityLevel,
            tdeeKcal = Energy.tdee(
                Bmr.of(current, profile.heightCm, profile.age, profile.sex),
                profile.activityLevel,
            ),
            cutTargetKcal = Energy.cutTarget(
                Energy.tdee(
                    Bmr.of(current, profile.heightCm, profile.age, profile.sex),
                    profile.activityLevel,
                ),
            ),
            ageError = draft.ageError,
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

    /** 再点一次已选中的性别就取消选择。 */
    fun setSex(sex: Sex) {
        viewModelScope.launch {
            val current = profiles.profile.value.sex
            profiles.setSex(if (current == sex) null else sex)
        }
    }

    fun setActivityLevel(level: ActivityLevel) {
        viewModelScope.launch {
            val current = profiles.profile.value.activityLevel
            profiles.setActivityLevel(if (current == level) null else level)
        }
    }

    fun setHeightText(text: String) {
        val filtered = text.filter { it.isDigit() }.take(3)
        drafts.value = drafts.value.copy(height = filtered, heightError = null)
        heightJob?.cancel()
        heightJob = viewModelScope.launch {
            delay(700)
            commitHeight(filtered)
        }
    }

    fun setAgeText(text: String) {
        val filtered = text.filter { it.isDigit() }.take(3)
        drafts.value = drafts.value.copy(age = filtered, ageError = null)
        ageJob?.cancel()
        ageJob = viewModelScope.launch {
            delay(700)
            commitAge(filtered)
        }
    }

    fun setReminderEnabled(enabled: Boolean) {
        val current = profiles.profile.value
        viewModelScope.launch {
            profiles.setReminder(enabled, current.reminderHour, current.reminderMinute)
            if (enabled) {
                ReminderScheduler.schedule(appContext, current.reminderHour, current.reminderMinute)
            } else {
                ReminderScheduler.cancel(appContext)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val current = profiles.profile.value
        viewModelScope.launch {
            profiles.setReminder(current.reminderEnabled, hour, minute)
            if (current.reminderEnabled) {
                ReminderScheduler.schedule(appContext, hour, minute)
            }
        }
    }

    private suspend fun commitHeight(text: String) {
        if (text.isBlank()) {
            profiles.setHeight(null)
            drafts.value = drafts.value.copy(height = null)
            return
        }
        val value = text.toDoubleOrNull()
        if (!Bmi.isValidHeight(value)) {
            drafts.value = drafts.value.copy(
                heightError = "身高请填 ${Bmi.MIN_HEIGHT_CM.toInt()}–${Bmi.MAX_HEIGHT_CM.toInt()} cm",
            )
            return
        }
        profiles.setHeight(value)
        drafts.value = drafts.value.copy(height = null, heightError = null)
    }

    private suspend fun commitAge(text: String) {
        if (text.isBlank()) {
            profiles.setAge(null)
            drafts.value = drafts.value.copy(age = null)
            return
        }
        val value = text.toIntOrNull()
        if (!Bmr.isValidAge(value)) {
            drafts.value = drafts.value.copy(ageError = "年龄请填 ${Bmr.MIN_AGE}–${Bmr.MAX_AGE}")
            return
        }
        profiles.setAge(value)
        drafts.value = drafts.value.copy(age = null, ageError = null)
    }
}
