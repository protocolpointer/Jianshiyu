package com.fatloss.diary.data

import com.fatloss.diary.data.db.DiaryDbHelper
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Profile
import com.fatloss.diary.domain.model.Sex
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class ProfileRepository(private val helper: DiaryDbHelper) {

    private val _profile = MutableStateFlow(Profile())
    val profile: StateFlow<Profile> = _profile.asStateFlow()

    private var loaded = false

    suspend fun ensureLoaded() {
        if (loaded) return
        _profile.value = withContext(Dispatchers.IO) { helper.readProfile() }
        loaded = true
    }

    suspend fun setHeight(heightCm: Double?) = update { it.copy(heightCm = heightCm) }

    suspend fun setUnit(unit: WeightUnit) = update { it.copy(unit = unit) }

    suspend fun setSex(sex: Sex?) = update { it.copy(sex = sex) }

    suspend fun setAge(age: Int?) = update { it.copy(age = age) }

    suspend fun setActivityLevel(level: ActivityLevel?) = update { it.copy(activityLevel = level) }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) = update {
        it.copy(reminderEnabled = enabled, reminderHour = hour, reminderMinute = minute)
    }

    private suspend fun update(transform: (Profile) -> Profile) {
        val next = transform(_profile.value)
        withContext(Dispatchers.IO) { helper.saveProfile(next) }
        _profile.value = next
    }
}
