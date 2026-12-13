package com.fatloss.diary.ui.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryCsv
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.data.TableImport
import com.fatloss.diary.data.XlsxReader
import com.fatloss.diary.domain.model.DiaryDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * 数据导入导出。走系统文件选择器，不申请存储权限，也不需要账号。
 * 支持 CSV 与 xlsx；xlsx 用自带的轻量解析，不引 POI。
 */
class DataTransferViewModel(
    private val repo: DiaryRepository,
    private val profiles: ProfileRepository,
    private val appContext: Context,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun suggestedFileName(): String = "简食鱼-${LocalDate.now()}.csv"

    fun dismissMessage() {
        _message.value = null
    }

    fun export(uri: Uri) {
        viewModelScope.launch {
            repo.ensureLoaded()
            val days = repo.days.value.values.sortedBy { it.date }
            if (days.isEmpty()) {
                _message.value = "还没有记录可以导出"
                return@launch
            }
            val csv = DiaryCsv.export(days)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(csv.toByteArray(Charsets.UTF_8))
                    } ?: error("无法打开目标文件")
                }.isSuccess
            }
            _message.value = if (ok) "已导出 ${days.size} 天记录" else "导出失败，换个位置再试"
        }
    }

    fun import(uri: Uri) {
        viewModelScope.launch {
            val name = displayName(uri)
            val isXlsx = name?.endsWith(".xlsx", ignoreCase = true) == true ||
                name?.endsWith(".xlsm", ignoreCase = true) == true

            val parsed = withContext(Dispatchers.IO) { runCatching { readAndMap(uri, name, isXlsx) } }
            val outcome = parsed.getOrNull()
            if (outcome == null || outcome.days.isEmpty()) {
                _message.value = parsed.exceptionOrNull()?.let { "导入失败：${it.message}" }
                    ?: "文件里没有识别到可用的记录"
                return@launch
            }

            repo.upsertAll(outcome.days)
            val skipped = if (outcome.skipped > 0) "，跳过 ${outcome.skipped} 行" else ""
            _message.value = "已导入 ${outcome.days.size} 天记录$skipped（同日期覆盖）"
        }
    }

    private class Outcome(val days: List<DiaryDay>, val skipped: Int)

    private fun readAndMap(uri: Uri, name: String?, isXlsx: Boolean): Outcome {
        if (isXlsx) {
            val rows = appContext.contentResolver.openInputStream(uri)?.use {
                XlsxReader.readFirstSheet(it)
            } ?: error("读不到文件")
            val result = TableImport.fromRows(rows, profiles.profile.value.unit, yearHint(name))
            return Outcome(result.days, result.skippedRows)
        }
        val text = appContext.contentResolver.openInputStream(uri)
            ?.bufferedReader()
            ?.use { it.readText() }
            ?: error("读不到文件")
        return Outcome(DiaryCsv.import(text), 0)
    }

    /** 「26年5月体重记录.xlsx」「2026-05」这类文件名里抠年份，用来补「5月10号」缺失的年。 */
    private fun yearHint(name: String?): Int? {
        if (name.isNullOrBlank()) return null
        Regex("(20\\d{2})").find(name)?.let { return it.groupValues[1].toIntOrNull() }
        Regex("(\\d{2})年").find(name)?.let { return 2000 + (it.groupValues[1].toIntOrNull() ?: 0) }
        return null
    }

    private fun displayName(uri: Uri): String? = runCatching {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
        }
    }.getOrNull()
}
