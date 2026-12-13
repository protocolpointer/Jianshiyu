package com.fatloss.diary.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryCsv
import com.fatloss.diary.data.DiaryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * CSV 导出 / 导入。走系统文件选择器，不申请存储权限，也不需要账号。
 */
class DataTransferViewModel(
    private val repo: DiaryRepository,
    private val appContext: Context,
) : ViewModel() {

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun suggestedFileName(): String = "脱肥鱼-${LocalDate.now()}.csv"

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
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
            }
            if (text.isNullOrBlank()) {
                _message.value = "读取文件失败"
                return@launch
            }
            val days = DiaryCsv.import(text)
            if (days.isEmpty()) {
                _message.value = "文件里没有可用的记录"
                return@launch
            }
            repo.upsertAll(days)
            _message.value = "已导入 ${days.size} 天记录（同日期覆盖）"
        }
    }
}
