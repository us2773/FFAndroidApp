package com.example.ffandroidapp.ui.integration

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.camera.view.PreviewView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ffandroidapp.capture.FaceGuideCamera
import com.example.ffandroidapp.capture.GuideViewModel
import com.example.ffandroidapp.ui.capture.CaptureScreen
import com.example.ffandroidapp.ui.capture.CapturePreparationScreen
import com.example.ffandroidapp.ui.capture.CaptureUiPhase
import com.example.ffandroidapp.ui.home.HomeScreen
import com.example.ffandroidapp.ui.result.ResultScreen
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme
import com.example.ffandroidapp.ui.users.RegistrationViewModel
import com.example.ffandroidapp.ui.users.UserConfirmationScreen
import com.example.ffandroidapp.ui.users.UserSelectionScreen
import kotlinx.coroutines.delay

private val waitingMessages = listOf(
    "今回の記録を分析するよ。毎日の記録を振り返ると、自分の表情の変化に気づくきっかけになるかもしれないね。",
    "結果が出るまで少しお待ちください。",
)

@Composable
fun IntegrationScreen(coordinator: IntegrationCoordinator, registration: RegistrationViewModel) {
    val context = LocalContext.current
    val users = coordinator.users.state
    val measurement = coordinator.measurement.state
    val registrationState = registration.state
    val stage = coordinator.stage
    var showPreview by rememberSaveable { mutableStateOf(false) }
    val recordingPreview = remember(context) { PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FIT_CENTER
    } }
    var recordingCamera by remember { mutableStateOf<FaceGuideCamera?>(null) }
    val recordingFace = remember { GuideViewModel() }
    val lifecycleOwner = LocalLifecycleOwner.current
    if (stage == IntegrationStage.Recording) {
        DisposableEffect(lifecycleOwner) {
            val camera = FaceGuideCamera(context, lifecycleOwner, recordingFace)
            recordingCamera = camera
            camera.start()
            onDispose {
                camera.close()
                if (recordingCamera === camera) recordingCamera = null
            }
        }
        LaunchedEffect(lifecycleOwner) {
            while (true) {
                delay(200)
                recordingFace.checkForStaleResult(SystemClock.elapsedRealtime())
            }
        }
    }
    LaunchedEffect(recordingCamera, showPreview) {
        recordingCamera?.setPreviewSurface(if (showPreview) recordingPreview.surfaceProvider else null)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) coordinator.startCapture() else coordinator.permissionDenied()
    }
    LaunchedEffect(users.error) { users.error?.let(coordinator::selectionError) }
    LaunchedEffect(registrationState.error) { registrationState.error?.let { coordinator.notifyError("ユーザ登録", it) } }
    LaunchedEffect(registrationState.registered) {
        registrationState.registered?.let { user -> coordinator.registeredUser(user); registration.clear() }
    }
    LaunchedEffect(measurement.result, stage) { coordinator.onMeasurementResult(measurement.result) }
    var messageIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(stage) {
        when (stage) {
            IntegrationStage.Home, IntegrationStage.Selecting -> showPreview = false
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
    BackHandler(enabled = backDestination(stage) != null) { coordinator.navigateBack() }
    BackHandler(enabled = stage == IntegrationStage.Saving || stage == IntegrationStage.Analyzing) { }
    FFAndroidAppTheme {
        when (stage) {
            IntegrationStage.Home -> HomeScreen(onStart = coordinator::openUserSelection)
            IntegrationStage.Selecting -> UserSelectionScreen(users, registrationState,
                onSelect = { user -> coordinator.users.select(user.userId); coordinator.selectUser() },
                onRefresh = coordinator.users::refresh, onRegister = registration::register,
                onDismissRegistration = registration::clear, onBack = coordinator::navigateBack)
            IntegrationStage.ConfirmingUser -> coordinator.selected?.let { user ->
                UserConfirmationScreen(userName = user.name, onConfirm = coordinator::confirmUser, onBack = coordinator::navigateBack)
            }
            IntegrationStage.Preparing -> CapturePreparationScreen(onStart = coordinator::startCapture, onBack = coordinator::navigateBack,
                showPreview = showPreview, onTogglePreview = { showPreview = !showPreview })
            IntegrationStage.Starting, IntegrationStage.Recording, IntegrationStage.Saving, IntegrationStage.Analyzing -> {
                val phase = when (stage) {
                    IntegrationStage.Recording -> CaptureUiPhase.Recording
                    IntegrationStage.Saving, IntegrationStage.Analyzing -> CaptureUiPhase.Analyzing
                    else -> CaptureUiPhase.Preparing
                }
                CaptureScreen(phase = phase, remainingSeconds = (10 - coordinator.elapsedSeconds).coerceAtLeast(0),
                    elapsedSeconds = coordinator.elapsedSeconds, userName = coordinator.selected?.name,
                    faceState = recordingFace.uiState,
                    previewView = recordingPreview, showPreview = showPreview,
                    onTogglePreview = { showPreview = !showPreview },
                    imageWidth = recordingFace.state.width, imageHeight = recordingFace.state.height,
                    previewError = recordingCamera?.previewError,
                    message = waitingMessages[messageIndex], onStart = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) coordinator.startCapture()
                        else permission.launch(Manifest.permission.CAMERA)
                    }, onCancel = coordinator::cancelCapture,
                    onBack = if (stage == IntegrationStage.Preparing) coordinator::navigateBack else null)
            }
            IntegrationStage.Results -> {
                var confirmHome by rememberSaveable { mutableStateOf(false) }
                BackHandler { confirmHome = true }
                Column(Modifier.fillMaxSize()) {
                    ResultScreen(coordinator.pages, Modifier.weight(1f))
                    OutlinedButton(onClick = { confirmHome = true }, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("ホームに戻る") }
                }
                if (confirmHome) {
                    AlertDialog(
                        onDismissRequest = { confirmHome = false },
                        title = { Text("ホームに戻りますか？") },
                        confirmButton = { TextButton(onClick = { confirmHome = false; coordinator.returnFromResultsToHome() }) { Text("はい") } },
                        dismissButton = { TextButton(onClick = { confirmHome = false }) { Text("いいえ") } },
                    )
                }
            }
        }
    }
}
