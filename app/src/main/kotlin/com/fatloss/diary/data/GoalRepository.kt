package com.fatloss.diary.data

import com.fatloss.diary.data.db.DiaryDbHelper
import com.fatloss.diary.domain.model.Goal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class GoalRepository(private val helper: DiaryDbHelper) {

    private val _goal = MutableStateFlow<Goal?>(null)
    val goal: StateFlow<Goal?> = _goal.asStateFlow()

    private var loaded = false

    suspend fun ensureLoaded() {
        if (loaded) return
        _goal.value = withContext(Dispatchers.IO) { helper.readGoal() }
        loaded = true
    }

    suspend fun save(goal: Goal) {
        withContext(Dispatchers.IO) { helper.saveGoal(goal) }
        _goal.value = goal
    }
}
