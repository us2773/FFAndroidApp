package com.example.ffandroidapp.ui.integration

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ffandroidapp.ui.capture.CaptureScreen
import com.example.ffandroidapp.ui.capture.CaptureUiPhase
import com.example.ffandroidapp.ui.home.HomeScreen
import com.example.ffandroidapp.ui.result.ResultScreen
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme
import kotlinx.coroutines.delay

private val waitingMessages = listOf(
    "今回の記録を分析するよ。毎日の記録を振り返ると、自分の表情の変化に気づくきっかけになるかもしれないね。",
    "結果が出るまで少しお待ちください。",
)

@Composable
fun IntegrationScreen(coordinator: IntegrationCoordinator) {
    val context = LocalContext.current
    val users = coordinator.users.state
    val measurement = coordinator.measurement.state
    val stage = coordinator.stage
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) coordinator.startCapture() else coordinator.permissionDenied()
    }
    LaunchedEffect(users.error) { users.error?.let(coordinator::selectionError) }
    LaunchedEffect(measurement.result, stage) { coordinator.onMeasurementResult(measurement.result) }
    var messageIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(stage) {
        when (stage) {
            IntegrationStage.Recording -> messageIndex = 0
            IntegrationStage.Analyzing -> {
                delay(1_000)
                while (true) {
                    delay(10_000)
                    messageIndex = (messageIndex + 1) % waitingMessages.size
                    delay(1_000)
                }
            }
            else -> Unit
        }
    }
    BackHandler(enabled = stage == IntegrationStage.Recording || stage == IntegrationStage.Starting) { coordinator.cancelCapture() }
    BackHandler(enabled = stage == IntegrationStage.Selecting) { coordinator.returnHome() }
    FFAndroidAppTheme {
        when (stage) {
            IntegrationStage.Home -> HomeScreen(onStart = coordinator::openUserSelection)
            IntegrationStage.Selecting -> {
                Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("名前を教えてね！", fontSize = 26.sp)
                    Text(when {
                        users.loading -> "ユーザを取得中…"
                        users.error != null -> users.error
                        !users.loaded -> "ユーザ一覧を準備中…"
                        users.users.isEmpty() -> "ユーザはまだいません"
                        else -> "ユーザを選んでね"
                    }, fontSize = 20.sp)
                    LazyColumn(Modifier.weight(1f)) {
                        items(users.users, key = { it.userId }) { user ->
                            val interactionSource = remember { MutableInteractionSource() }
                            val indication = LocalIndication.current
                            Row(Modifier.fillMaxWidth().clickable(interactionSource = interactionSource, indication = indication, enabled = !users.loading) { coordinator.users.select(user.userId) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = users.selected?.userId == user.userId, onClick = { coordinator.users.select(user.userId) }, enabled = !users.loading)
                                Text(user.name, fontSize = 22.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(onClick = coordinator.users::refresh, enabled = !users.loading) { Text("一覧を更新") }
                        Button(onClick = coordinator::selectUser, enabled = users.selected != null && !users.loading && users.error == null) { Text("次へ") }
                    }
                }
            }
            IntegrationStage.Preparing, IntegrationStage.Starting, IntegrationStage.Recording, IntegrationStage.Saving, IntegrationStage.Analyzing -> {
                val phase = when (stage) {
                    IntegrationStage.Recording -> CaptureUiPhase.Recording
                    IntegrationStage.Saving, IntegrationStage.Analyzing -> CaptureUiPhase.Analyzing
                    else -> CaptureUiPhase.Preparing
                }
                CaptureScreen(phase = phase, remainingSeconds = (10 - coordinator.elapsedSeconds).coerceAtLeast(0),
                    elapsedSeconds = coordinator.elapsedSeconds, userName = coordinator.selected?.name,
                    message = waitingMessages[messageIndex], onStart = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) coordinator.startCapture()
                        else permission.launch(Manifest.permission.CAMERA)
                    }, onCancel = coordinator::cancelCapture)
            }
            IntegrationStage.Results -> {
                Column(Modifier.fillMaxSize()) {
                    ResultScreen(coordinator.pages, Modifier.weight(1f))
                    OutlinedButton(onClick = coordinator::returnToSelection, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("ユーザ選択に戻る") }
                }
            }
        }
    }
}
