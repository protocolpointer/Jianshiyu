package com.fatloss.diary.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fatloss.diary.R
import com.fatloss.diary.di.AppContainer
import com.fatloss.diary.ui.goal.GoalViewModel
import com.fatloss.diary.ui.history.HistoryScreen
import com.fatloss.diary.ui.history.HistoryViewModel
import com.fatloss.diary.ui.profile.ProfileViewModel
import com.fatloss.diary.ui.settings.DataTransferViewModel
import com.fatloss.diary.ui.settings.SettingsScreen
import com.fatloss.diary.ui.settings.VisionViewModel
import com.fatloss.diary.ui.today.TodayScreen
import com.fatloss.diary.ui.today.TodayViewModel
import com.fatloss.diary.ui.trend.TrendScreen
import com.fatloss.diary.ui.trend.TrendViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FatLossApp(container: AppContainer) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var pendingDate by remember { mutableStateOf<LocalDate?>(null) }
    val repository = container.diary

    val goalViewModel: GoalViewModel = viewModel {
        GoalViewModel(repository, container.goals, container.profile)
    }
    val profileViewModel: ProfileViewModel = viewModel {
        ProfileViewModel(repository, container.profile, container.goals, container.appContext)
    }
    val visionViewModel: VisionViewModel = viewModel { VisionViewModel(container.vision) }
    val dataTransferViewModel: DataTransferViewModel = viewModel {
        DataTransferViewModel(repository, container.profile, container.appContext)
    }
    val progress by goalViewModel.progress.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("今日") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                    label = { Text("记录") },
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { TrendIcon() },
                    label = { Text("趋势") },
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("我的") },
                )
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (tab) {
                0 -> TodayScreen(
                    viewModel = viewModel { TodayViewModel(repository, container.profile, container.photos, container.vision) },
                    requestDate = pendingDate,
                    onRequestConsumed = { pendingDate = null },
                    progress = progress,
                )

                1 -> HistoryScreen(
                    viewModel = viewModel { HistoryViewModel(repository, container.profile) },
                    onOpenDay = { date ->
                        pendingDate = date
                        tab = 0
                    },
                )

                2 -> TrendScreen(
                    viewModel = viewModel { TrendViewModel(repository, container.profile) },
                )

                else -> SettingsScreen(
                    visionViewModel = visionViewModel,
                    goalViewModel = goalViewModel,
                    profileViewModel = profileViewModel,
                    dataTransferViewModel = dataTransferViewModel,
                )
            }
        }
    }
}

/** core 图标库里没有折线图图标，画一个约 24dp 的上扬折线。 */
@Composable
private fun TrendIcon() {
    val color = LocalContentColor.current
    Canvas(modifier = Modifier.size(24.dp)) {
        val width = size.width
        val height = size.height
        val stroke = 2.dp.toPx()
        val path = Path().apply {
            moveTo(width * 0.10f, height * 0.72f)
            lineTo(width * 0.36f, height * 0.46f)
            lineTo(width * 0.56f, height * 0.58f)
            lineTo(width * 0.88f, height * 0.26f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawLine(
            color = color,
            start = Offset(width * 0.64f, height * 0.26f),
            end = Offset(width * 0.88f, height * 0.26f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(width * 0.88f, height * 0.26f),
            end = Offset(width * 0.88f, height * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}
