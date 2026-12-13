package com.fatloss.diary.ui.settings

import androidx.lifecycle.ViewModel
import com.fatloss.diary.data.VisionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 拍照识别的配置：只管 API Key 的读写。 */
class VisionViewModel(private val vision: VisionRepository) : ViewModel() {

    private val _key = MutableStateFlow(vision.apiKey())
    val key: StateFlow<String> = _key.asStateFlow()

    fun save(key: String) {
        vision.saveApiKey(key)
        _key.value = vision.apiKey()
    }

    fun clear() = save("")
}
