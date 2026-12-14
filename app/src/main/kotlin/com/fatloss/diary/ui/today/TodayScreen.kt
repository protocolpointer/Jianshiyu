package com.fatloss.diary.ui.today

import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.fatloss.diary.domain.model.ActivityLevel
import com.fatloss.diary.domain.model.Energy
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import java.time.Instant
import java.time.ZoneOffset
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalDensity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.fatloss.diary.domain.model.MealSlot
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fatloss.diary.domain.model.GoalProgress
import com.fatloss.diary.ui.goal.MiniProgress
import com.fatloss.diary.ui.quotes.Quotes
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.CHINA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    requestDate: LocalDate?,
    onRequestConsumed: () -> Unit,
    progress: GoalProgress? = null,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showSavedDialog by remember { mutableStateOf(false) }
    var showWeightTimePicker by remember { mutableStateOf(false) }
    var photoSlot by remember { mutableStateOf<MealSlot?>(null) }
    var cameraTemp by remember { mutableStateOf<java.io.File?>(null) }
    var previewPhoto by remember { mutableStateOf<String?>(null) }
    var previewSlot by remember { mutableStateOf<MealSlot?>(null) }

    val context = LocalContext.current
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val slot = photoSlot
        val file = cameraTemp
        photoSlot = null
        cameraTemp = null
        if (ok && slot != null && file != null) viewModel.attachCameraPhoto(slot, file)
    }
    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val slot = photoSlot
        photoSlot = null
        if (uri != null && slot != null) viewModel.attachPhoto(slot, uri)
    }

    fun shootPhoto(slot: MealSlot) {
        val file = viewModel.newCameraTempFile()
        cameraTemp = file
        photoSlot = slot
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        cameraLauncher.launch(uri)
    }

    fun pickPhoto(slot: MealSlot) {
        photoSlot = slot
        galleryLauncher.launch("image/*")
    }

    fun openPhoto(slot: MealSlot, name: String?) {
        if (name == null) return
        previewSlot = slot
        previewPhoto = name
    }

    LaunchedEffect(requestDate) {
        if (requestDate != null) {
            viewModel.openDate(requestDate)
            onRequestConsumed()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // 日期栏固定在顶部：滚到页面底部时也能直接切换日期
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            DateBar(
                label = buildDateLabel(state.date),
                canGoNext = state.canGoNext,
                onPrevious = viewModel::previousDay,
                onNext = viewModel::nextDay,
                onPickDate = { showDatePicker = true },
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        QuoteCard(date = state.date)

        WeightCard(
            weightText = state.weightText,
            unitLabel = state.unit.label,
            weightTime = state.weightTime,
            onWeightChange = viewModel::setWeightText,
            onStep = viewModel::stepWeight,
            onStepTime = viewModel::stepWeightTime,
            onPickTime = { showWeightTimePicker = true },
            onTimeChange = viewModel::setWeightTimeText,
        )

        EnergyCard(
            activityLevel = state.activityLevel,
            onActivityChange = viewModel::setActivityLevel,
            bmrKcal = state.bmrKcal,
            tdeeKcal = state.tdeeKcal,
            burnedKcal = state.burnedKcal,
            exerciseKcal = state.exerciseKcal,
            cutTargetKcal = state.cutTargetKcal,
            hasWeight = state.weightKg != null,
        )

        MealField(
            label = "早餐",
            value = state.breakfast,
            placeholder = "吃了什么？比如：两个鸡蛋、一杯豆浆",
            kcalValue = state.breakfastKcalText,
            onKcalChange = viewModel::setBreakfastKcal,
            onChange = viewModel::setBreakfast,
            photoName = state.breakfastPhoto,
            onShoot = { shootPhoto(MealSlot.BREAKFAST) },
            onPick = { pickPhoto(MealSlot.BREAKFAST) },
            onOpenPhoto = { openPhoto(MealSlot.BREAKFAST, state.breakfastPhoto) },
            photoFileOf = viewModel::photoFile,
            onAnalyze = { viewModel.analyzePhoto(MealSlot.BREAKFAST) },
            onSharePhoto = { sharePhotoToDoubao(context, viewModel.photoFile(state.breakfastPhoto), "早餐") },
        )
        MealField(
            label = "午餐",
            value = state.lunch,
            placeholder = "比如：鸡肉饭，饭剩了三分之一",
            kcalValue = state.lunchKcalText,
            onKcalChange = viewModel::setLunchKcal,
            onChange = viewModel::setLunch,
            photoName = state.lunchPhoto,
            onShoot = { shootPhoto(MealSlot.LUNCH) },
            onPick = { pickPhoto(MealSlot.LUNCH) },
            onOpenPhoto = { openPhoto(MealSlot.LUNCH, state.lunchPhoto) },
            photoFileOf = viewModel::photoFile,
            onAnalyze = { viewModel.analyzePhoto(MealSlot.LUNCH) },
            onSharePhoto = { sharePhotoToDoubao(context, viewModel.photoFile(state.lunchPhoto), "午餐") },
        )
        MealField(
            label = "晚餐",
            value = state.dinner,
            placeholder = "比如：半碗杂粮饭、清炒青菜、两条鱼",
            kcalValue = state.dinnerKcalText,
            onKcalChange = viewModel::setDinnerKcal,
            onChange = viewModel::setDinner,
            photoName = state.dinnerPhoto,
            onShoot = { shootPhoto(MealSlot.DINNER) },
            onPick = { pickPhoto(MealSlot.DINNER) },
            onOpenPhoto = { openPhoto(MealSlot.DINNER, state.dinnerPhoto) },
            photoFileOf = viewModel::photoFile,
            onAnalyze = { viewModel.analyzePhoto(MealSlot.DINNER) },
            onSharePhoto = { sharePhotoToDoubao(context, viewModel.photoFile(state.dinnerPhoto), "晚餐") },
        )

        if (state.snackVisible) {
            MealField(
                label = "加餐",
                value = state.snack,
                placeholder = "下午茶、夜宵、零食…",
                kcalValue = state.snackKcalText,
                onKcalChange = viewModel::setSnackKcal,
                onChange = viewModel::setSnack,
                photoName = state.snackPhoto,
                onShoot = { shootPhoto(MealSlot.SNACK) },
                onPick = { pickPhoto(MealSlot.SNACK) },
                onOpenPhoto = { openPhoto(MealSlot.SNACK, state.snackPhoto) },
                photoFileOf = viewModel::photoFile,
                onAnalyze = { viewModel.analyzePhoto(MealSlot.SNACK) },
            onSharePhoto = { sharePhotoToDoubao(context, viewModel.photoFile(state.snackPhoto), "加餐") },
                trailing = {
                    TextButton(onClick = viewModel::clearSnack) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
            )
        } else {
            TextButton(onClick = viewModel::toggleSnack) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" 加餐（可选）")
            }
        }

        if (state.exerciseVisible) {
            MealField(
                label = "锻炼",
                value = state.exercise,
                placeholder = "做了什么锻炼？比如：快走 30 分钟、跳绳 1000 个",
                kcalValue = state.exerciseKcalText,
                onKcalChange = viewModel::setExerciseKcal,
                onChange = viewModel::setExercise,
                kcalLabel = "消耗",
                showPhoto = false,
                trailing = {
                    TextButton(onClick = viewModel::clearExercise) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
            )
        } else {
            TextButton(onClick = viewModel::toggleExercise) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(" 锻炼（可选）")
            }
        }

        MealField(
            label = "今日总结",
            value = state.summary,
            placeholder = "今天感觉怎么样？哪里做得好，明天注意什么",
            kcalValue = "",
            onKcalChange = {},
            hiddenKcal = true,
            minLines = 3,
            onChange = viewModel::setSummary,
        )

        Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "今日总摄入",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${state.totalKcal} 大卡",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.totalKcal > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
                // 列出分项，避免某个折叠餐次的热量看不见却算在总数里
                val parts = listOfNotNull(
                    state.breakfastKcal?.let { "早 $it" },
                    state.lunchKcal?.let { "午 $it" },
                    state.dinnerKcal?.let { "晚 $it" },
                    state.snackKcal?.let { "加餐 $it" },
                )
            if (parts.size > 1) {
                Text(
                    text = parts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End,
                )
            }
        }
        Text(
            text = when {
                state.dirty -> "有未保存的修改，点「保存」才会写进记录"
                state.lastSavedAt != null -> "已保存 " + timeFormatter.format(
                    java.time.Instant.ofEpochMilli(state.lastSavedAt!!)
                        .atZone(java.time.ZoneId.systemDefault())
                )
                else -> " "
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (state.dirty) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = { viewModel.saveNow { showSavedDialog = true } },
                modifier = Modifier.weight(1f),
            ) {
                Text("保存")
            }
            OutlinedButton(
                onClick = { showDeleteDialog = true },
                enabled = state.hasContent,
                modifier = Modifier.weight(1f),
            ) {
                Text("删除", color = if (state.hasContent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        }

        // 固定页脚：不随内容滚走，否则等于没有
        progress?.let {
            Surface(tonalElevation = 3.dp) {
                MiniProgress(
                    progress = it,
                    unit = state.unit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }
    }

    state.pendingDate?.let { target ->
        AlertDialog(
            onDismissRequest = viewModel::cancelPending,
            title = { Text("有未保存的修改") },
            text = { Text("${dateFormatter.format(target)} 还没切换过去。这一天改过的内容要保存吗？") },
            confirmButton = {
                TextButton(onClick = { viewModel.resolvePending(true) }) { Text("保存并切换") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resolvePending(false) }) { Text("放弃修改") }
            },
        )
    }

    if (showWeightTimePicker) {
        val initial = state.weightTime?.split(":")?.mapNotNull { it.toIntOrNull() }
        val timeState = rememberTimePickerState(
            initialHour = initial?.getOrNull(0) ?: java.time.LocalTime.now().hour,
            initialMinute = initial?.getOrNull(1) ?: java.time.LocalTime.now().minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showWeightTimePicker = false },
            title = { Text("称重时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setWeightTime(timeState.hour, timeState.minute)
                        showWeightTimePicker = false
                    },
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showWeightTimePicker = false }) { Text("取消") }
            },
        )
    }

    if (showSavedDialog) {
        AlertDialog(
            onDismissRequest = { showSavedDialog = false },
            title = { Text("保存成功") },
            text = { Text("这一天的体重、三餐和总结都已经存好了。") },
            confirmButton = {
                TextButton(onClick = { showSavedDialog = false }) { Text("好") }
            },
        )
    }

    if (showDatePicker) {
        val todayMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis <= todayMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            viewModel.openDate(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    // 识别结果：加载中 / 失败 / 成功三种形态共用同一个弹窗
    state.analysisSlot?.let { slot ->
        Dialog(onDismissRequest = { viewModel.dismissAnalysis() }) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "「${slot.label}」热量估算",
                        style = MaterialTheme.typography.titleMedium,
                    )

                    when {
                        state.analyzing -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("正在识别…", style = MaterialTheme.typography.bodyMedium)
                        }

                        state.analysisError != null -> {
                            if (state.analysisMissingKey) {
                                Text(
                                    text = "还没有配置 API Key",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "去「我的 → 拍照识别热量」填一个自己的火山方舟 Key。" +
                                        "每个使用者各自申请，本应用不内置任何密钥。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "申请：火山方舟控制台 → API Key 管理 → 创建；" +
                                        "模型 doubao-seed-2-1-pro-260915",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = state.analysisError.orEmpty(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }

                        state.analysis != null -> {
                            val analysis = state.analysis!!
                            if (analysis.isEmpty) {
                                Text("图里没看出食物", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                analysis.foods.forEach { food ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(food.name, style = MaterialTheme.typography.bodyMedium)
                                            if (food.portion.isNotBlank()) {
                                                Text(
                                                    text = food.portion,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${food.kcal} 大卡",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = "合计",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "${analysis.totalKcal} 大卡",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (analysis.note.isNotBlank()) {
                                Text(
                                    text = analysis.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.analysis?.let { analysis ->
                            if (!analysis.isEmpty && analysis.totalKcal > 0) {
                                TextButton(onClick = { viewModel.applyAnalysisKcal() }) {
                                    Text("填入 ${analysis.totalKcal} 大卡")
                                }
                            }
                        }
                        if (state.analysisError != null && !state.analysisMissingKey) {
                            TextButton(onClick = { viewModel.analyzePhoto(slot) }) { Text("重试") }
                        }
                        TextButton(onClick = { viewModel.dismissAnalysis() }) { Text("关闭") }
                    }
                }
            }
        }
    }

    previewSlot?.let { slot ->
        val name = previewPhoto
        if (name != null) {
            Dialog(onDismissRequest = { previewSlot = null; previewPhoto = null }) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "「${slot.label}」的照片",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
                            null, name,
                        ) {
                            value = withContext(Dispatchers.IO) {
                                viewModel.photoFile(name)
                                    ?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                                    ?.let { it.asImageBitmap() }
                            }
                        }
                        bitmap?.let { image ->
                            Image(
                                bitmap = image,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 400.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = {
                                    sharePhotoToDoubao(
                                        context,
                                        viewModel.photoFile(name),
                                        slot.label,
                                    )
                                },
                            ) { Text("分享给豆包") }
                            TextButton(
                                onClick = {
                                    viewModel.removePhoto(slot)
                                    previewSlot = null
                                    previewPhoto = null
                                },
                            ) {
                                Text("删除", color = MaterialTheme.colorScheme.error)
                            }
                            TextButton(onClick = { previewSlot = null; previewPhoto = null }) {
                                Text("关闭")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除 ${dateFormatter.format(state.date)} 的记录？") },
            text = { Text("这一天记的体重、三餐、热量和总结都会被清空，无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDay()
                        showDeleteDialog = false
                    }
                ) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            },
        )
    }}

private fun buildDateLabel(date: LocalDate): String {
    val base = dateFormatter.format(date)
    return if (date == LocalDate.now()) "$base · 今天" else base
}

@Composable
private fun DateBar(
    label: String,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPickDate: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "前一天")
        }
        // 点日期直接跳到指定那天，不用一天天翻
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onPickDate)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            Icon(
                Icons.Filled.ArrowDropDown,
                contentDescription = "选择日期",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "后一天",
                tint = if (canGoNext) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
            )
        }
    }
}

@Composable
private fun QuoteCard(date: LocalDate) {
    var quote by remember(date) { mutableStateOf(Quotes.forDate(date)) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 8.dp, bottom = 16.dp),
        ) {
            // 「换一句」放进标题行：句子长短只影响下面的文字，不会把它推来推去
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "每日语录",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { quote = Quotes.next(quote) }) {
                    Text("换一句")
                }
            }
            // 固定成两行高度：句子长短不再让整张卡片变大变小
            val quoteMinHeight = with(LocalDensity.current) {
                (MaterialTheme.typography.bodyLarge.lineHeight * 2).toDp()
            }
            Text(
                text = "「$quote」",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = quoteMinHeight)
                    .padding(end = 8.dp),
            )
        }
    }
}

private val STEP_LABEL_WIDTH = 72.dp
private val STEP_BUTTON_WIDTH = 50.dp
private const val TIME_STEP_MINUTES = 10

@Composable
private fun WeightCard(
    weightText: String,
    unitLabel: String,
    weightTime: String?,
    onWeightChange: (String) -> Unit,
    onStep: (Double) -> Unit,
    onStepTime: (Int) -> Unit,
    onPickTime: () -> Unit,
    onTimeChange: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "今日体重",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(STEP_LABEL_WIDTH),
                )
                TextButton(onClick = { onStep(-0.1) }, modifier = Modifier.width(STEP_BUTTON_WIDTH)) {
                    Text("−")
                }
                OutlinedTextField(
                    value = weightText,
                    onValueChange = onWeightChange,
                    singleLine = true,
                    placeholder = { Text("—") },
                    suffix = { Text(unitLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onStep(0.1) }, modifier = Modifier.width(STEP_BUTTON_WIDTH)) {
                    Text("+")
                }
            }
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "测量时间",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.width(STEP_LABEL_WIDTH),
                )
                TextButton(
                    onClick = { onStepTime(-TIME_STEP_MINUTES) },
                    modifier = Modifier.width(STEP_BUTTON_WIDTH),
                ) { Text("−") }
                // 可直接键入（数字自动补冒号），右侧按钮仍可开时间盘
                OutlinedTextField(
                    value = weightTime.orEmpty(),
                    onValueChange = onTimeChange,
                    singleLine = true,
                    placeholder = { Text("未填") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        IconButton(onClick = onPickTime, modifier = Modifier.size(36.dp)) {
                            ClockGlyph()
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { onStepTime(TIME_STEP_MINUTES) },
                    modifier = Modifier.width(STEP_BUTTON_WIDTH),
                ) { Text("+") }
            }
        }
    }
}

@Composable
private fun MealField(
    label: String,
    value: String,
    placeholder: String,
    kcalValue: String,
    onKcalChange: (String) -> Unit,
    hiddenKcal: Boolean = false,
    minLines: Int = 2,
    trailing: (@Composable () -> Unit)? = null,
    onChange: (String) -> Unit,
    photoName: String? = null,
    onShoot: () -> Unit = {},
    onPick: () -> Unit = {},
    onOpenPhoto: () -> Unit = {},
    photoFileOf: (String) -> java.io.File? = { null },
    onSharePhoto: () -> Unit = {},
    onAnalyze: () -> Unit = {},
    /** 热量输入框前面的字，锻炼场景用「消耗」。 */
    kcalLabel: String = "热量",
    /** 是否显示拍照/相册这一行。 */
    showPhoto: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            // 快到上限时才显示计数，平时不打扰
            if (value.length >= 400) {
                Text(
                    text = "${value.length}/${TodayViewModel.MAX_TEXT_LENGTH}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (value.length >= TodayViewModel.MAX_TEXT_LENGTH) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (!hiddenKcal) {
                KcalInput(value = kcalValue, onChange = onKcalChange, label = kcalLabel)
            }
            trailing?.invoke()
        }
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
            minLines = minLines,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth(),
        )
        if (!hiddenKcal && showPhoto) {
            MealPhotoRow(
                photoName = photoName,
                fileOf = photoFileOf,
                onShoot = onShoot,
                onPick = onPick,
                onOpenPhoto = onOpenPhoto,
                onSharePhoto = onSharePhoto,
                onAnalyze = onAnalyze,
            )
        }
    }
}

/**
 * 餐次照片：没拍时给「拍照 / 相册」，拍过就显示缩略图 + 分享给豆包。
 *
 * 拍照走系统相机（不会申请相机权限），分享用 ACTION_SEND，
 * 装了豆包就直接发给豆包，没装就弹系统选择器。
 */
@Composable
private fun MealPhotoRow(
    photoName: String?,
    fileOf: (String) -> java.io.File?,
    onShoot: () -> Unit,
    onPick: () -> Unit,
    onOpenPhoto: () -> Unit,
    onSharePhoto: () -> Unit,
    onAnalyze: () -> Unit,
) {
    val thumbnail by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, photoName) {
        value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            photoName?.let { fileOf(it) }
                ?.let { android.graphics.BitmapFactory.decodeFile(it.absolutePath) }
                ?.let { it.asImageBitmap() }
        }
    }

    if (photoName == null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onShoot, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("拍照", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onClick = onPick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("相册", style = MaterialTheme.typography.labelLarge)
            }
            Text(
                text = "拍下来，回头能对照着看",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        Row(verticalAlignment = Alignment.CenterVertically) {
            thumbnail?.let { image ->
                Image(
                    bitmap = image,
                    contentDescription = "餐次照片",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onOpenPhoto() },
                )
                Spacer(Modifier.width(10.dp))
            }
            TextButton(onClick = onAnalyze, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("识别热量", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onClick = onSharePhoto, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("分享", style = MaterialTheme.typography.labelLarge)
            }
            TextButton(onClick = onOpenPhoto, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("查看", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** 餐次右侧的紧凑热量输入框：一行文字，不占半屏。 */
@Composable
private fun KcalInput(value: String, onChange: (String) -> Unit, label: String = "热量") {
    Row(
        modifier = Modifier
            .padding(start = 12.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .width(52.dp)
                .padding(horizontal = 6.dp),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterEnd) {
                    if (value.isBlank()) {
                        Text(
                            text = "0",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    innerTextField()
                }
            },
        )
        Text(
            text = "大卡",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
/**
 * 这一天的活动水平与能量账。
 *
 * 活动水平存在「这一天」上：改今天的不会动以前的记录，
 * 新的一天会沿用上一次的选择。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnergyCard(
    activityLevel: ActivityLevel?,
    onActivityChange: (ActivityLevel) -> Unit,
    bmrKcal: Int?,
    tdeeKcal: Int?,
    burnedKcal: Int?,
    exerciseKcal: Int?,
    cutTargetKcal: Int?,
    hasWeight: Boolean,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("活动水平", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = activityLevel == level,
                        onClick = { onActivityChange(level) },
                        label = { Text(level.label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            activityLevel?.let {
                Text(
                    text = it.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (bmrKcal != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "基础代谢",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "$bmrKcal 大卡/天",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            when {
                tdeeKcal != null -> {
                    val totalBurn = burnedKcal ?: tdeeKcal
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "今日总消耗",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "$totalBurn 大卡",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if ((exerciseKcal ?: 0) > 0) {
                        Text(
                            text = "活动消耗 $tdeeKcal + 锻炼 ${exerciseKcal ?: 0}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    cutTargetKcal?.let {
                        Text(
                            text = "减脂建议摄入 ≈ $it 大卡/天（缺口 ${Energy.DEFAULT_DEFICIT}）",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                !hasWeight -> Text(
                    text = "先在上面记个体重，才能算出今天大概消耗多少",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Text(
                    text = "选一个活动水平，就能算出今天大概消耗多少",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
/** 画一个 20dp 的时钟图标：core 图标库里没有时钟，避免为此引入整个 extended 包。 */
@Composable
private fun ClockGlyph() {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = Modifier.size(18.dp)) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension / 2 - stroke / 2
        val center = center
        drawCircle(
            color = color,
            radius = radius,
            center = center,
            style = Stroke(width = stroke),
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, center.y - radius * 0.55f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x + radius * 0.45f, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
/** 把照片发给豆包；没装豆包就退化成系统分享选择器。 */
private fun sharePhotoToDoubao(context: Context, file: java.io.File?, mealLabel: String) {
    if (file == null || !file.isFile) return
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val text = "$mealLabel 大概有多少大卡？帮我估个数值，尽量具体一点。"
    val base = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(base, "把照片发给 AI 估算热量")
    val direct = Intent(base).setPackage(DOUBAO_PACKAGE)
    val target = if (direct.resolveActivity(context.packageManager) != null) direct else chooser
    runCatching { context.startActivity(target) }
        .onFailure { runCatching { context.startActivity(chooser) } }
}

private const val DOUBAO_PACKAGE = "com.larus.nova"
