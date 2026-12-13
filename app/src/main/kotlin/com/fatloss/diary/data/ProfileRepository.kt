package com.fatloss.diary.data

import com.fatloss.diary.data.db.DiaryDbHelper
import com.fatloss.diary.domain.model.Profile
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

    suspend fun setHeight(heightCm: Double?) {
        val next = _profile.value.copy(heightCm = heightCm)
        withContext(Dispatchers.IO) { helper.saveProfile(next) }
        _profile.value = next
    }

    suspend fun setUnit(unit: WeightUnit) {
        val next = _profile.value.copy(unit = unit)
        withContext(Dispatchers.IO) { helper.saveProfile(next) }
        _profile.value = next
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        val next = _profile.value.copy(
            reminderEnabled = enabled,
            reminderHour = hour,
            reminderMinute = minute,
        )
        withContext(Dispatchers.IO) { helper.saveProfile(next) }
        _profile.value = next
    }
}
