package com.fatloss.diary.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fatloss.diary.data.DiaryRepository
import com.fatloss.diary.data.ProfileRepository
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Bmr
import com.fatloss.diary.domain.model.Energy
import com.fatloss.diary.data.PhotoStore
import com.fatloss.diary.data.VisionRepository
import com.fatloss.diary.domain.model.MealSlot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.WeightUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TodayUiState(
    val date: LocalDate,
    val weightText: String = "",
    val breakfast: String = "",
    val lunch: String = "",
    val dinner: String = "",
    val snack: String = "",
    val summary: String = "",
    val canGoNext: Boolean = false,
    val lastSavedAt: Long? = null,
    val snackVisible: Boolean = false,
    val unit: WeightUnit = WeightUnit.KG,
    /** 有改动但还没保存。 */
    val dirty: Boolean = false,
    /** 想切到这一天，但因为没保存而先问一下。 */
    val pendingDate: LocalDate? = null,
    val breakfastKcalText: String = "",
    val lunchKcalText: String = "",
    val dinnerKcalText: String = "",
    val snackKcalText: String = "",
    val exercise: String = "",
    val exerciseKcalText: String = "",
    val exerciseVisible: Boolean = false,
    val activityLevel: ActivityLevel? = null,
    /** 称重时间 HH:mm。 */
    val weightTime: String? = null,
    val breakfastPhoto: String? = null,
    val lunchPhoto: String? = null,
    val dinnerPhoto: String? = null,
    val snackPhoto: String? = null,
    /** 正在识别照片热量。 */
    val analyzing: Boolean = false,
    /** 识别结果，非空时界面弹结果框。 */
    val analysis: com.fatloss.diary.domain.model.FoodAnalysis? = null,
    val analysisError: String? = null,
    /** 失败原因是「还没配 Key」，界面改成显示申请指引。 */
    val analysisMissingKey: Boolean = false,
    /** 结果属于哪一餐；不为空就表示结果框开着。 */
    val analysisSlot: MealSlot? = null,
    /** 当天的基础代谢与总消耗，跟着体重和活动水平实时算。 */
    val bmrKcal: Int? = null,
    val tdeeKcal: Int? = null,
    /** 今日总消耗 = 活动消耗 + 锻炼消耗。 */
    val burnedKcal: Int? = null,
    val cutTargetKcal: Int? = null,
) {
    private fun kcalOf(text: String): Int? =
        text.toIntOrNull()?.takeIf { it in 0..20000 }

    val breakfastKcal: Int? get() = kcalOf(breakfastKcalText)
    val lunchKcal: Int? get() = kcalOf(lunchKcalText)
    val dinnerKcal: Int? get() = kcalOf(dinnerKcalText)
    val snackKcal: Int? get() = kcalOf(snackKcalText)
    val exerciseKcal: Int? get() = kcalOf(exerciseKcalText)

    /** 当天总摄入（含加餐）。一个都没填时是 0。 */
    val totalKcal: Int
        get() = (breakfastKcal ?: 0) + (lunchKcal ?: 0) +
            (dinnerKcal ?: 0) + (snackKcal ?: 0)
    /** 这一天是否写过任何内容，决定「删除」按钮是否可用。 */
    val hasContent: Boolean
        get() = weightKg != null ||
            breakfast.isNotBlank() ||
            lunch.isNotBlank() ||
            dinner.isNotBlank() ||
            snack.isNotBlank() ||
            exercise.isNotBlank() ||
            (exerciseKcal ?: 0) > 0 ||
            summary.isNotBlank()

    /** 输入框里的数字按当前单位解析，换算回 kg 再校验范围。 */
    val weightKg: Double?
        get() = weightText.toDoubleOrNull()
            ?.let { unit.toKg(it) }
            ?.takeIf { it in 20.0..300.0 }
}

/**
 * 今日页。写入只发生在两个时刻：点「保存」，或在「未保存就切日期」时选择保存。
 * 打字过程不会碰数据库——之前那套 600ms 防抖自动保存会和「保存」按钮的语义打架。
 */
class TodayViewModel(
    private val repo: DiaryRepository,
    private val profiles: ProfileRepository,
    private val photos: PhotoStore,
    private val vision: VisionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TodayUiState(date = LocalDate.now()))
    val state: StateFlow<TodayUiState> = _state.asStateFlow()

    private var loaded = false

    init {
        viewModelScope.launch {
            repo.ensureLoaded()
            profiles.ensureLoaded()
            loaded = true
            load(_state.value.date)
        }
        // 切换单位后，输入框和已保存的数值都要按新单位重新展示
        viewModelScope.launch {
            profiles.profile.collect { profile ->
                if (loaded && profile.unit != _state.value.unit) {
                    load(_state.value.date)
                }
            }
        }
    }

    /** 外部（历史列表）请求打开某一天。 */
    fun openDate(date: LocalDate) = requestDate(date)

    fun previousDay() = requestDate(_state.value.date.minusDays(1))

    fun nextDay() = requestDate(_state.value.date.plusDays(1))

    /** 有未保存修改时先挂起，等用户决定；否则直接切换。 */
    private fun requestDate(date: LocalDate) {
        if (!loaded) return
        if (date == _state.value.date) return
        if (date.isAfter(LocalDate.now())) return
        if (_state.value.dirty) {
            _state.value = _state.value.copy(pendingDate = date)
        } else {
            load(date)
        }
    }

    /** 用户对「要不要保存」的选择。 */
    fun resolvePending(saveChanges: Boolean) {
        val target = _state.value.pendingDate ?: return
        viewModelScope.launch {
            if (saveChanges) persist(_state.value)
            _state.value = _state.value.copy(pendingDate = null)
            load(target)
        }
    }

    fun cancelPending() {
        _state.value = _state.value.copy(pendingDate = null)
    }

    /** 手动保存；写完之后回调，界面据此弹提示。 */
    fun saveNow(onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            persist(_state.value)
            onSaved()
        }
    }

    fun setWeightText(text: String) {
        val filtered = text.filter { it.isDigit() || it == '.' }.take(6)
        update { it.copy(weightText = filtered) }
    }

    /** delta 以当前显示单位计。 */
    fun stepWeight(deltaInUnit: Double) {
        val currentKg = _state.value.weightKg ?: return
        val unit = _state.value.unit
        val nextKg = unit.toKg(unit.fromKg(currentKg) + deltaInUnit).coerceIn(20.0, 300.0)
        update { it.copy(weightText = formatInUnit(unit, nextKg)) }
    }

    fun setBreakfast(text: String) = update { it.copy(breakfast = clamp(text)) }
    fun setLunch(text: String) = update { it.copy(lunch = clamp(text)) }
    fun setDinner(text: String) = update { it.copy(dinner = clamp(text)) }
    fun setSnack(text: String) = update { it.copy(snack = clamp(text)) }
    fun setSummary(text: String) = update { it.copy(summary = clamp(text)) }

    fun setBreakfastKcal(text: String) = update { it.copy(breakfastKcalText = sanitizeKcal(text)) }
    fun setLunchKcal(text: String) = update { it.copy(lunchKcalText = sanitizeKcal(text)) }
    fun setDinnerKcal(text: String) = update { it.copy(dinnerKcalText = sanitizeKcal(text)) }
    fun setSnackKcal(text: String) = update { it.copy(snackKcalText = sanitizeKcal(text)) }

    fun setExercise(text: String) = update { it.copy(exercise = clamp(text)) }
    fun setExerciseKcal(text: String) = update { it.copy(exerciseKcalText = sanitizeKcal(text)) }
    fun toggleExercise() = update { it.copy(exerciseVisible = !it.exerciseVisible) }
    fun clearExercise() = update {
        it.copy(exercise = "", exerciseKcalText = "", exerciseVisible = false)
    }

    /** 照片按「日期_餐次」命名，同一天同一餐重拍即覆盖。 */
    private fun photoName(slot: MealSlot): String =
        PhotoStore.nameFor(_state.value.date.toString(), slot.name.lowercase())

    fun attachPhoto(slot: MealSlot, uri: android.net.Uri) {
        viewModelScope.launch {
            val name = photoName(slot)
            val ok = withContext(Dispatchers.IO) { photos.save(uri, name) }
            if (ok) applyPhoto(slot, name)
        }
    }

    /** 相机先写到临时文件，再压缩进正式目录。 */
    fun attachCameraPhoto(slot: MealSlot, tempFile: java.io.File) {
        viewModelScope.launch {
            val name = photoName(slot)
            val ok = withContext(Dispatchers.IO) { photos.saveFromFile(tempFile, name) }
            if (ok) applyPhoto(slot, name)
        }
    }

    fun removePhoto(slot: MealSlot) {
        val current = photoOf(_state.value, slot) ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { photos.delete(current) }
            applyPhoto(slot, null)
        }
    }

    private fun applyPhoto(slot: MealSlot, name: String?) = when (slot) {
        MealSlot.BREAKFAST -> update { it.copy(breakfastPhoto = name) }
        MealSlot.LUNCH -> update { it.copy(lunchPhoto = name) }
        MealSlot.DINNER -> update { it.copy(dinnerPhoto = name) }
        MealSlot.SNACK -> update { it.copy(snackPhoto = name) }
    }

    fun photoFile(name: String?): java.io.File? = photos.fileOf(name)

    /** 把这张照片交给豆包识别。需要先配置 API Key。 */
    fun analyzePhoto(slot: MealSlot) {
        val name = photoOf(_state.value, slot) ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                analyzing = true,
                analysis = null,
                analysisError = null,
                analysisSlot = slot,
            )
            val bytes = withContext(Dispatchers.IO) { photos.fileOf(name)?.readBytes() }
            val result = if (bytes == null) {
                Result.failure(IllegalStateException("照片文件不见了"))
            } else {
                vision.analyze(bytes)
            }
            val error = result.exceptionOrNull()?.message
            _state.value = _state.value.copy(
                analyzing = false,
                analysis = result.getOrNull(),
                analysisError = error,
                analysisMissingKey = error == VisionRepository.MISSING_KEY_MESSAGE,
            )
        }
    }

    /**
     * 把识别结果填进对应餐次。
     *
     * 热量覆盖；文字也按识别结果重写，一行一个食物，
     * 顺序和弹窗里一致：食物名 · 分量 · 热量。
     */
    fun applyAnalysisKcal() {
        val state = _state.value
        val slot = state.analysisSlot ?: return
        val analysis = state.analysis ?: return
        val kcalText = analysis.totalKcal.toString()
        val foodsText = analysis.foods
            .joinToString("\n") { food ->
                // 三样都写：名称 · 分量 · 热量；模型没给分量时也留个占位
                val portion = food.portion.trim().ifBlank { "分量未识别" }
                listOf(food.name, portion, "${food.kcal} 大卡").joinToString(" · ")
            }
            .take(MAX_TEXT_LENGTH)

        fun slotText(current: String): String = foodsText.ifBlank { current }

        _state.value = state.copy(
            breakfastKcalText = if (slot == MealSlot.BREAKFAST) kcalText else state.breakfastKcalText,
            lunchKcalText = if (slot == MealSlot.LUNCH) kcalText else state.lunchKcalText,
            dinnerKcalText = if (slot == MealSlot.DINNER) kcalText else state.dinnerKcalText,
            snackKcalText = if (slot == MealSlot.SNACK) kcalText else state.snackKcalText,
            breakfast = if (slot == MealSlot.BREAKFAST) slotText(state.breakfast) else state.breakfast,
            lunch = if (slot == MealSlot.LUNCH) slotText(state.lunch) else state.lunch,
            dinner = if (slot == MealSlot.DINNER) slotText(state.dinner) else state.dinner,
            snack = if (slot == MealSlot.SNACK) slotText(state.snack) else state.snack,
            analysis = null,
            analysisError = null,
            analysisMissingKey = false,
            analysisSlot = null,
        ).copy(dirty = true)
        _state.value = withEnergy(_state.value)
    }

    fun dismissAnalysis() {
        _state.value = _state.value.copy(
            analyzing = false,
            analysis = null,
            analysisError = null,
            analysisMissingKey = false,
            analysisSlot = null,
        )
    }

    /** 相机要先有一个可写的目标文件。 */
    fun newCameraTempFile(): java.io.File = photos.newCameraTempFile()

    private fun photoOf(state: TodayUiState, slot: MealSlot): String? = when (slot) {
        MealSlot.BREAKFAST -> state.breakfastPhoto
        MealSlot.LUNCH -> state.lunchPhoto
        MealSlot.DINNER -> state.dinnerPhoto
        MealSlot.SNACK -> state.snackPhoto
    }

    fun setWeightTime(hour: Int, minute: Int) = update {
        it.copy(weightTime = "%02d:%02d".format(hour, minute))
    }

    /**
     * 手动输入称重时间：只留数字，超过两位自动补冒号。
     * 输入到 4 位时就是 HH:mm，落库前再统一补齐与校验。
     */
    fun setWeightTimeText(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(4)
        val masked = if (digits.length <= 2) digits else digits.take(2) + ":" + digits.drop(2)
        update { it.copy(weightTime = masked.ifBlank { null }) }
    }

    /** 按分钟步进称重时间；还没填过就从当前时间起算。 */
    fun stepWeightTime(deltaMinutes: Int) = update { state ->
        val base = normalizeTime(state.weightTime)
            ?.split(":")
            ?.map { it.toInt() }
            ?: java.time.LocalTime.now().let { listOf(it.hour, it.minute) }
        val next = java.time.LocalTime.of(base[0], base[1]).plusMinutes(deltaMinutes.toLong())
        state.copy(weightTime = "%02d:%02d".format(next.hour, next.minute))
    }

    /**
     * 把「7」「754」「0754」都补成 HH:mm：
     * 1-2 位当小时、3 位当 H:mm、4 位当 HH:mm，越界则夹到合法范围。
     */
    private fun normalizeTime(text: String?): String? {
        val digits = text?.filter { it.isDigit() }.orEmpty()
        if (digits.isEmpty()) return null
        val hour: Int
        val minute: Int
        when (digits.length) {
            1, 2 -> { hour = digits.toInt(); minute = 0 }
            3 -> { hour = digits.first().toString().toInt(); minute = digits.drop(1).toInt() }
            else -> { hour = digits.take(2).toInt(); minute = digits.drop(2).take(2).toInt() }
        }
        return "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
    }

    /** 再点一次已选中的活动水平就清空。 */
    fun setActivityLevel(level: ActivityLevel) = update {
        it.copy(activityLevel = if (it.activityLevel == level) null else level)
    }

    fun toggleSnack() = update { it.copy(snackVisible = !it.snackVisible) }

    /** 清空并收起加餐栏。 */
    fun clearSnack() = update { it.copy(snack = "", snackVisible = false) }

    /** 删除这一天的记录（直接落库，不需要再保存）。 */
    fun deleteDay() {
        val date = _state.value.date
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val day = repo.dayOrEmpty(date)
                photos.delete(day.breakfastPhoto)
                photos.delete(day.lunchPhoto)
                photos.delete(day.dinnerPhoto)
                photos.delete(day.snackPhoto)
            }
            repo.delete(date)
            load(date)
            _state.value = _state.value.copy(lastSavedAt = null)
        }
    }

    private fun update(transform: (TodayUiState) -> TodayUiState) {
        _state.value = withEnergy(transform(_state.value)).copy(dirty = true)
    }

    /** 体重或活动水平一变，基础代谢和总消耗就要跟着重算。 */
    private fun withEnergy(state: TodayUiState): TodayUiState {
        val profile = profiles.profile.value
        val bmr = Bmr.of(state.weightKg, profile.heightCm, profile.age, profile.sex)
        val tdee = Energy.tdee(bmr, state.activityLevel)
        return state.copy(
            bmrKcal = bmr,
            tdeeKcal = tdee,
            burnedKcal = Energy.burned(tdee, state.exerciseKcal),
            cutTargetKcal = Energy.cutTarget(Energy.burned(tdee, state.exerciseKcal)),
        )
    }

    private suspend fun persist(state: TodayUiState) {
        // 统一在这里截断：粘贴、恢复历史数据都走这一条路
        val day = DiaryDay(
            date = state.date,
            weightKg = state.weightKg?.let { state.unit.roundForStorage(it) },
            breakfast = clamp(state.breakfast),
            lunch = clamp(state.lunch),
            dinner = clamp(state.dinner),
            snack = clamp(state.snack),
            summary = clamp(state.summary),
            exercise = clamp(state.exercise),
            exerciseKcal = kcalOf(state.exerciseKcalText),
            breakfastKcal = kcalOf(state.breakfastKcalText),
            lunchKcal = kcalOf(state.lunchKcalText),
            dinnerKcal = kcalOf(state.dinnerKcalText),
            snackKcal = kcalOf(state.snackKcalText),
            activityLevel = state.activityLevel,
            weightTime = normalizeTime(state.weightTime),
            breakfastPhoto = state.breakfastPhoto,
            lunchPhoto = state.lunchPhoto,
            dinnerPhoto = state.dinnerPhoto,
            snackPhoto = state.snackPhoto,
        )
        // 全空的日期不落库；原本有内容被清空的则删掉，避免留下幽灵空行
        if (day.hasContent) repo.save(day) else repo.delete(state.date)
        _state.value = _state.value.copy(
            lastSavedAt = System.currentTimeMillis(),
            dirty = false,
            // 输入「7」保存后显示成 07:00，避免下次打开对不上
            weightTime = normalizeTime(state.weightTime),
        )
    }

    private fun load(date: LocalDate) {
        val day = repo.dayOrEmpty(date)
        val unit = profiles.profile.value.unit
        _state.value = TodayUiState(
            date = date,
            weightText = day.weightKg?.let { formatInUnit(unit, it) } ?: "",
            breakfast = day.breakfast,
            lunch = day.lunch,
            dinner = day.dinner,
            snack = day.snack,
            summary = day.summary,
            exercise = day.exercise,
            exerciseKcalText = day.exerciseKcal?.toString() ?: "",
            exerciseVisible = day.exercise.isNotBlank() || day.exerciseKcal != null,
            canGoNext = date.isBefore(LocalDate.now()),
            lastSavedAt = null,
            // 加餐只要有热量也要展开，否则那笔热量会「隐身」却仍计入总计
            snackVisible = day.snack.isNotBlank() || day.snackKcal != null,
            unit = unit,
            dirty = false,
            pendingDate = null,
            breakfastKcalText = day.breakfastKcal?.toString() ?: "",
            lunchKcalText = day.lunchKcal?.toString() ?: "",
            dinnerKcalText = day.dinnerKcal?.toString() ?: "",
            snackKcalText = day.snackKcal?.toString() ?: "",
            // 当天没设过就沿用之前最近一次的选择
            // 优先级：当天设过 > 之前最近一次 > 档案里的默认值
            weightTime = day.weightTime,
            analyzing = false,
            analysis = null,
            analysisError = null,
            analysisMissingKey = false,
            analysisSlot = null,
            // 文件可能已被删（换机恢复、手动清理），指向空文件的记录不算数
            breakfastPhoto = day.breakfastPhoto?.takeIf { photos.exists(it) },
            lunchPhoto = day.lunchPhoto?.takeIf { photos.exists(it) },
            dinnerPhoto = day.dinnerPhoto?.takeIf { photos.exists(it) },
            snackPhoto = day.snackPhoto?.takeIf { photos.exists(it) },
            activityLevel = day.activityLevel
                ?: repo.activityLevelAsOf(date)
                ?: profiles.profile.value.activityLevel,
        ).let(::withEnergy)
    }

    private fun formatInUnit(unit: WeightUnit, kg: Double): String = "%.1f".format(unit.fromKg(kg))

    /** 单个文本字段的字数上限，超出直接截断（粘贴一长串时尤其需要）。 */
    companion object {
        const val MAX_TEXT_LENGTH = 512
    }

    private fun sanitizeKcal(text: String): String = text.filter { it.isDigit() }.take(5)

    private fun kcalOf(text: String): Int? = text.toIntOrNull()?.takeIf { it in 0..20000 }

    private fun clamp(text: String): String =
        if (text.length <= MAX_TEXT_LENGTH) text else text.take(MAX_TEXT_LENGTH)
}
