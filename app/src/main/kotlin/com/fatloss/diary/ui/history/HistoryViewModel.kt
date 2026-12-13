package com.fatloss.diary.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class HistoryUiState(
    val days: List<DiaryDay> = emptyList(),
    val totalDays: Int = 0,
    val thisWeek: Int = 0,
    val streak: Int = 0,
    val unit: WeightUnit = WeightUnit.KG,
)

class HistoryViewModel(
    repo: DiaryRepository,
    profiles: ProfileRepository,
) : ViewModel() {

    val state: StateFlow<HistoryUiState> = combine(repo.days, profiles.profile) { snapshot, profile ->
        val filled = snapshot.values.filter { it.hasContent }.sortedByDescending { it.date }
        val byDate = filled.associateBy { it.date }

        val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        var streak = 0
        var cursor = LocalDate.now()
        if (byDate[cursor] == null) cursor = cursor.minusDays(1)
        while (byDate[cursor] != null) {
            streak++
            cursor = cursor.minusDays(1)
        }

        HistoryUiState(
            days = filled,
            totalDays = filled.size,
            thisWeek = filled.count { !it.date.isBefore(monday) },
            streak = streak,
            unit = profile.unit,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(),
    )
}
