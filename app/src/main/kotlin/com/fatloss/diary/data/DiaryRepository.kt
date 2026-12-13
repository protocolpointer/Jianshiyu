package com.fatloss.diary.data

import com.fatloss.diary.data.db.DiaryDbHelper
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.DiaryDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * 内存里保留全量日记（十年也就三千多行），写入后更新快照，
 * 界面订阅 StateFlow 即可，不必每次查询数据库。
 */
class DiaryRepository(private val helper: DiaryDbHelper) {

    private val _days = MutableStateFlow<Map<LocalDate, DiaryDay>>(emptyMap())
    val days: StateFlow<Map<LocalDate, DiaryDay>> = _days.asStateFlow()

    private var loaded = false

    suspend fun ensureLoaded() {
        if (loaded) return
        val rows = withContext(Dispatchers.IO) { helper.readAll() }
        _days.value = rows.associateBy { it.date }
        loaded = true
    }

    fun dayOrEmpty(date: LocalDate): DiaryDay = _days.value[date] ?: DiaryDay.empty(date)

    suspend fun save(day: DiaryDay) {
        val stamped = day.copy(updatedAt = System.currentTimeMillis())
        withContext(Dispatchers.IO) { helper.upsert(stamped) }
        _days.value = _days.value + (stamped.date to stamped)
    }

    /** 批量写入（CSV 导入用）。同一天覆盖。 */
    suspend fun upsertAll(days: List<DiaryDay>) {
        if (days.isEmpty()) return
        val stamped = days.map { it.copy(updatedAt = System.currentTimeMillis()) }
        withContext(Dispatchers.IO) { stamped.forEach { helper.upsert(it) } }
        val merged = _days.value.toMutableMap()
        stamped.forEach { merged[it.date] = it }
        _days.value = merged
    }

    suspend fun delete(date: LocalDate) {
        withContext(Dispatchers.IO) { helper.delete(date) }
        _days.value = _days.value - date
    }

    suspend fun clearAll() {
        withContext(Dispatchers.IO) { helper.clearAll() }
        _days.value = emptyMap()
    }

    /**
     * 某天「沿用的」活动水平：取这一天或更早最近一次设置过的值。
     * 这样新的一天会自然继承上次的选择，而已经设过的日子不会被后来的改动覆盖。
     */
    fun activityLevelAsOf(date: LocalDate): ActivityLevel? {
        _days.value.values
            .filter { it.activityLevel != null && !it.date.isAfter(date) }
            .maxByOrNull { it.date }
            ?.let { return it.activityLevel }
        return null
    }}
