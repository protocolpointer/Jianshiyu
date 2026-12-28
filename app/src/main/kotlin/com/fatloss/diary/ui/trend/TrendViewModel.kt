package com.fatloss.diary.ui.trend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class TrendUiState(
    val trend: WeightTrend = WeightTrend(
        range = TrendRange.MONTH,
        startDate = LocalDate.now(),
        endDate = LocalDate.now(),
        points = emptyList(),
    ),
    val unit: WeightUnit = WeightUnit.KG,
    val selectedDetail: WeightPointDetail? = null,
)

class TrendViewModel(
    repo: DiaryRepository,
    profiles: ProfileRepository,
) : ViewModel() {

    private val selectedRange = MutableStateFlow(TrendRange.MONTH)
    private val selectedDate = MutableStateFlow<LocalDate?>(null)

    val state: StateFlow<TrendUiState> = combine(
        repo.days,
        profiles.profile,
        selectedRange,
        selectedDate,
    ) { snapshot, profile, range, date ->
        val today = LocalDate.now()
        val days = snapshot.values.toList()
        val trend = buildWeightTrend(days, range, today)
        val selected = date?.takeIf { day -> trend.points.any { it.date == day } }
        TrendUiState(
            trend = trend,
            unit = profile.unit,
            selectedDetail = selected?.let { buildPointDetail(days, it, today) },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrendUiState(),
    )

    fun selectRange(range: TrendRange) {
        if (selectedRange.value == range) return
        selectedRange.value = range
        selectedDate.value = null
    }

    fun selectPoint(date: LocalDate?) {
        selectedDate.value = date
    }
}
