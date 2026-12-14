package com.example.ffandroidapp.ui.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ffandroidapp.capture.FaceGuideCamera
import com.example.ffandroidapp.capture.FaceGuideIcon
import com.example.ffandroidapp.capture.FaceGuidance
import com.example.ffandroidapp.capture.GuideViewModel
import com.example.ffandroidapp.ui.common.BackButton
import kotlinx.coroutines.delay

internal fun guidanceText(guidance: FaceGuidance): String = when (guidance) {
    FaceGuidance.UNKNOWN -> "顔を確認しているよ"
    FaceGuidance.FACE_NOT_DETECTED -> "顔が見える位置に来てね"
    FaceGuidance.MULTIPLE_FACES -> "他の人が映ってるよ"
    FaceGuidance.MOVE_CLOSER -> "もう少しカメラに近づいてみてね"
    FaceGuidance.MOVE_FARTHER_AWAY -> "もう少しカメラから離れてみてね"
    FaceGuidance.FACE_OUT_OF_FRAME -> "顔全体が映る位置に移動してね"
    FaceGuidance.FACE_FORWARD -> "顔をまっすぐにしてね"
    FaceGuidance.STRAIGHTEN_HEAD -> "首をまっすぐにしてね"
    FaceGuidance.READY -> "いい感じ！撮影開始ボタンを押してね"
}

@androidx.camera.core.ExperimentalGetImage
@Composable
internal fun CapturePreparationScreen(onStart: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val vm = remember { GuideViewModel() }
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) request.launch(Manifest.permission.CAMERA) }
    val camera = remember(granted, owner) { if (granted) FaceGuideCamera(context, owner, vm) else null }
    DisposableEffect(camera) {
        camera?.start()
        onDispose { camera?.close() }
    }
    LaunchedEffect(camera) {
        if (camera != null) while (true) {
            delay(200)
            vm.checkForStaleResult(SystemClock.elapsedRealtime())
        }
    }
    val state = vm.uiState
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val wide = maxWidth >= 600.dp
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("準備", color = Color(0xFF102D3D), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            if (wide) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    FaceGuideIcon(state, Modifier.weight(1f).fillMaxHeight())
                    PreparationContent(state.guidance, granted, { request.launch(Manifest.permission.CAMERA) },
                        { camera?.close(); onStart() }, Modifier.weight(1.4f).fillMaxHeight())
                }
            } else {
                FaceGuideIcon(state, Modifier.fillMaxWidth().weight(.4f))
                PreparationContent(state.guidance, granted, { request.launch(Manifest.permission.CAMERA) },
                    { camera?.close(); onStart() }, Modifier.fillMaxWidth().weight(.6f))
            }
            Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.BottomStart) {
                BackButton(onClick = onBack)
            }
        }
    }
}

@Composable
private fun PreparationContent(guidance: FaceGuidance, granted: Boolean, onRequest: () -> Unit,
    onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth().border(1.5.dp, Color(0xFF102D3D), RoundedCornerShape(20.dp))
            .padding(20.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("顔はまっすぐ\nリラックスしてね\n\n僕が笑顔のときは\n顔がしっかり映ってるってことだよ",
                    textAlign = TextAlign.Center, color = Color(0xFF102D3D), fontSize = 20.sp, lineHeight = 29.sp)
                Spacer(Modifier.height(20.dp))
                Text(if (granted) guidanceText(guidance) else "カメラの使用を許可してね",
                    textAlign = TextAlign.Center, color = Color(0xFF102D3D), fontSize = 22.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (granted) {
            Button(onClick = onStart, enabled = guidance == FaceGuidance.READY,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF087BAF)),
                modifier = Modifier.heightIn(min = 56.dp)) { Text("撮影開始", fontSize = 20.sp) }
        } else {
            Button(onClick = onRequest, modifier = Modifier.heightIn(min = 56.dp)) { Text("カメラを許可", fontSize = 20.sp) }
        }
    }
}
