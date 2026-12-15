package com.example.ffandroidapp.ui.capture

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ffandroidapp.capture.FaceGuideIcon
import com.example.ffandroidapp.capture.FaceDisplay
import com.example.ffandroidapp.capture.UIState
import com.example.ffandroidapp.ui.common.BackButton
import com.example.ffandroidapp.ui.common.FaceScreenLayout

private val Blue = Color(0xFF087BAF)
private val Ink = Color(0xFF102D3D)

enum class CaptureUiPhase { Preparing, Recording, Analyzing }

/** Presentation only: the caller owns the capture state, timing and message. */
@Composable
fun CaptureScreen(phase: CaptureUiPhase, remainingSeconds: Int, elapsedSeconds: Int, userName: String?, message: String?, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, faceState: UIState = UIState(display = FaceDisplay.FACE), previewView: PreviewView? = null, showPreview: Boolean = false, onTogglePreview: (() -> Unit)? = null, imageWidth: Int = 1, imageHeight: Int = 1, previewError: String? = null) {
    FaceScreenLayout(
        title = when (phase) {
            CaptureUiPhase.Preparing -> "準備"
            CaptureUiPhase.Recording -> "撮影中… 残り${remainingSeconds.coerceAtLeast(0)}秒"
            CaptureUiPhase.Analyzing -> "分析中…"
        },
        onBack = if (phase == CaptureUiPhase.Preparing) onBack else null,
        modifier = modifier,
        footerAction = if (phase == CaptureUiPhase.Recording && onTogglePreview != null) {
            { CameraToggle(showPreview, onTogglePreview) }
        } else null,
        face = { faceModifier -> CaptureFace(phase, faceState, previewView, showPreview, imageWidth, imageHeight, previewError, faceModifier) },
        content = { contentModifier ->
            CaptureContent(phase, elapsedSeconds, userName, message, onStart, onCancel, contentModifier)
        }
    )
}

@Composable
private fun CaptureFace(phase: CaptureUiPhase, faceState: UIState, previewView: PreviewView?, showPreview: Boolean,
    imageWidth: Int, imageHeight: Int, previewError: String?, modifier: Modifier) {
    var displayedPhase by remember { mutableStateOf(phase) }
    val opacity = remember { Animatable(1f) }
    LaunchedEffect(phase) {
        if (displayedPhase == CaptureUiPhase.Recording && phase == CaptureUiPhase.Analyzing) {
            opacity.animateTo(0f, tween(500))
            displayedPhase = phase
            opacity.animateTo(1f, tween(500))
        } else {
            displayedPhase = phase
            opacity.snapTo(1f)
        }
    }
    val state = if (displayedPhase == CaptureUiPhase.Recording) faceState
        else UIState(display = FaceDisplay.FACE)
    key(displayedPhase == CaptureUiPhase.Analyzing) {
        val fadeModifier = modifier.graphicsLayer { alpha = opacity.value }
        if (displayedPhase == CaptureUiPhase.Recording && previewView != null) {
            CameraFlipFace(state, showPreview, previewView, imageWidth, imageHeight, previewError, fadeModifier)
        } else {
            FaceGuideIcon(state, fadeModifier,
                colorOverride = if (displayedPhase == CaptureUiPhase.Analyzing) Color.Black else null)
        }
    }
}

@Composable
private fun CaptureContent(phase: CaptureUiPhase, elapsedSeconds: Int, userName: String?, message: String?, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    var displayedPhase by remember { mutableStateOf(phase) }
    var displayedMessage by remember { mutableStateOf(message) }
    val opacity = remember { Animatable(1f) }
    LaunchedEffect(phase, message) {
        val fade = (displayedPhase == CaptureUiPhase.Recording && phase == CaptureUiPhase.Analyzing) ||
            (displayedPhase == CaptureUiPhase.Analyzing && phase == CaptureUiPhase.Analyzing && displayedMessage != message)
        if (fade) opacity.animateTo(0f, tween(500)) else opacity.snapTo(0f)
        displayedPhase = phase
        displayedMessage = message
        if (fade) opacity.animateTo(1f, tween(500)) else opacity.snapTo(1f)
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().weight(1f).border(1.5.dp, Ink, RoundedCornerShape(20.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacity.value }.verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                val status = when (displayedPhase) {
                    CaptureUiPhase.Preparing -> "顔はまっすぐ\nリラックスしてね\n\n準備ができたら\n撮影開始ボタンを押してね"
                    CaptureUiPhase.Recording -> if (elapsedSeconds >= 7) "今、表情を撮影中だよ。\nもうすぐ終わるよ！" else "今、表情を撮影中だよ。\n顔は動かさず、でも自然な状態で。"
                    CaptureUiPhase.Analyzing -> {
                        val name = userName?.trim().takeUnless { it.isNullOrEmpty() }
                        "今、${name?.let { "${it}さんの" } ?: ""}表情を分析中だよ。\n撮影は終わったので、動いても大丈夫だよ。"
                    }
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(status, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Ink, fontSize = 22.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium)
                    if (displayedPhase != CaptureUiPhase.Preparing && !displayedMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(32.dp))
                        Text(displayedMessage!!.replace(Regex("。(?=[^\\n])"), "。\n"), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Ink, fontSize = 22.sp, lineHeight = 32.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
            if (phase != CaptureUiPhase.Analyzing) {
                Button(onClick = if (phase == CaptureUiPhase.Recording) onCancel else onStart, colors = ButtonDefaults.buttonColors(containerColor = Blue), modifier = Modifier.heightIn(min = 56.dp)) {
                    Text(if (phase == CaptureUiPhase.Recording) "中断" else "撮影開始", fontSize = 20.sp, modifier = Modifier.padding(horizontal = 24.dp))
                }
            }
        }
    }
}
