package com.fatloss.diary.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fatloss.diary.domain.model.PaceStatus
import com.fatloss.diary.ui.goal.GoalViewModel
import com.fatloss.diary.ui.goal.ProgressCard
import com.fatloss.diary.ui.profile.BodyCard
import com.fatloss.diary.ui.profile.ProfileViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日", Locale.CHINA)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    visionViewModel: VisionViewModel,
    goalViewModel: GoalViewModel,
    profileViewModel: ProfileViewModel,
    dataTransferViewModel: DataTransferViewModel,
    modifier: Modifier = Modifier,
) {
    val progress by goalViewModel.progress.collectAsStateWithLifecycle()
    val draft by goalViewModel.draft.collectAsStateWithLifecycle()
    val goal by goalViewModel.goal.collectAsStateWithLifecycle()
    val unit by goalViewModel.unit.collectAsStateWithLifecycle()
    val profileState by profileViewModel.state.collectAsStateWithLifecycle()
    val transferMessage by dataTransferViewModel.message.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showGoalSavedDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri -> if (uri != null) dataTransferViewModel.export(uri) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) dataTransferViewModel.import(uri) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) profileViewModel.setReminderEnabled(true)
    }

    LaunchedEffect(Unit) {
        if (goalViewModel.draft.value.startWeightText.isBlank()) {
            goalViewModel.startEditing()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        progress?.let { ProgressCard(it, unit) }

        BodyCard(
            state = profileState,
            onHeightChange = profileViewModel::setHeightText,
            onAgeChange = profileViewModel::setAgeText,
            onSexChange = profileViewModel::setSex,
            onUnitChange = profileViewModel::setUnit,
        )

        // ---------- 每日提醒 ----------
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("每日提醒", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "到点提醒你记录体重和饮食",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = profileState.reminderEnabled,
                        onCheckedChange = { checked ->
                            if (!checked) {
                                profileViewModel.setReminderEnabled(false)
                            } else if (canPostNotifications(context)) {
                                profileViewModel.setReminderEnabled(true)
                            } else {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = profileState.reminderEnabled) { showTimePicker = true }
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "提醒时间",
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (profileState.reminderEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = profileState.reminderText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (profileState.reminderEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }

        // ---------- 拍照识别 ----------
        VisionCard(visionViewModel)

        // ---------- 导出 / 导入 ----------
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("导出 / 导入", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "支持导入 .xlsx 和 .csv：按表头识别「日期 / 体重 / 早午晚 / 总结」等列，体重列写了「斤」会自动换算。导入同日期会覆盖。照片只存本机，不在导出范围内。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { exportLauncher.launch(dataTransferViewModel.suggestedFileName()) },
                        modifier = Modifier.weight(1f),
                    ) { Text("导出") }
                    Button(
                        onClick = {
                            importLauncher.launch(
                                arrayOf(
                                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("导入") }
                }
                transferMessage?.let { message ->
                    Snackbar(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(message, modifier = Modifier.weight(1f))
                            TextButton(onClick = dataTransferViewModel::dismissMessage) { Text("好") }
                        }
                    }
                }
            }
        }

        // ---------- 目标 ----------
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = when {
                        goal == null -> "设定目标"
                        progress?.status == PaceStatus.ACHIEVED -> "目标已达成，要不再定一个？"
                        else -> "修改目标"
                    },
                    style = MaterialTheme.typography.titleSmall,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = draft.startWeightText,
                        onValueChange = goalViewModel::setStartWeight,
                        label = { Text("起始体重") },
                        suffix = { Text(unit.label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draft.goalWeightText,
                        onValueChange = goalViewModel::setGoalWeight,
                        label = { Text("目标体重") },
                        suffix = { Text(unit.label) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "目标日期",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = draft.targetDate?.format(dayFormatter) ?: "未选择",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                draft.error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Button(onClick = { goalViewModel.save { showGoalSavedDialog = true } }, modifier = Modifier.fillMaxWidth()) {
                    Text("保存目标")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("关于", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "数据只存在这台手机本地，没有账号、不上传服务器。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showGoalSavedDialog) {
        AlertDialog(
            onDismissRequest = { showGoalSavedDialog = false },
            title = { Text("保存成功") },
            text = { Text("目标已经更新，进度条会按新目标重新计算。") },
            confirmButton = {
                TextButton(onClick = { showGoalSavedDialog = false }) { Text("好") }
            },
        )
    }

    if (showDatePicker) {
        val initialMillis = (draft.targetDate ?: LocalDate.now().plusDays(90))
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            goalViewModel.setTargetDate(picked)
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

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = profileState.reminderHour,
            initialMinute = profileState.reminderMinute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("提醒时间") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileViewModel.setReminderTime(timeState.hour, timeState.minute)
                        showTimePicker = false
                    }
                ) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("取消") }
            },
        )
    }
}

private fun canPostNotifications(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
    ) == PackageManager.PERMISSION_GRANTED
}
/** 拍照识别热量：填 API Key 才能用，明确告知照片会上传。 */
@Composable
private fun VisionCard(viewModel: VisionViewModel) {
    val savedKey by viewModel.key.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("拍照识别热量", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "让豆包看照片，估算这餐多少大卡。需要你自己的 API Key——" +
                    "每个使用者各自申请，本应用不内置任何密钥，也不替你保管到别处。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (savedKey.isBlank() || editing) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.trim() },
                    label = { Text("火山方舟 API Key") },
                    singleLine = true,
                    visualTransformation = if (showKey) {
                        androidx.compose.ui.text.input.VisualTransformation.None
                    } else {
                        androidx.compose.ui.text.input.PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        TextButton(onClick = { showKey = !showKey }) {
                            Text(if (showKey) "隐藏" else "显示", style = MaterialTheme.typography.labelSmall)
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            viewModel.save(draft)
                            draft = ""
                            editing = false
                        },
                        enabled = draft.isNotBlank(),
                    ) { Text("保存") }
                    if (savedKey.isNotBlank()) {
                        TextButton(onClick = { editing = false; draft = "" }) { Text("取消") }
                    }
                }
            } else {
                Text(
                    text = "已配置（${savedKey.take(6)}…${savedKey.takeLast(4)}）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editing = true }) { Text("更换") }
                    TextButton(onClick = { viewModel.clear() }) {
                        Text("清除", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Text(
                text = "怎么申请：火山方舟控制台（console.volcengine.com/ark）→ API Key 管理 → 创建。" +
                    "模型选 doubao-seed-2-1-pro-260915。按量计费，费用由申请者自付。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "未填 Key 时不会联网，照片只留在本机。",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}