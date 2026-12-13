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
            onActivityChange = profileViewModel::setActivityLevel,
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

        // ---------- 导出 / 导入 ----------
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("导出 / 导入", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "支持导入 .xlsx 和 .csv：按表头识别「日期 / 体重 / 早午晚 / 总结」等列，体重列写了「斤」会自动换算。导入同日期会覆盖。",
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
