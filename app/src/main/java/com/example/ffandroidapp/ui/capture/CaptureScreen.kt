package com.example.ffandroidapp.ui.capture

import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF087BAF)
private val Ink = Color(0xFF102D3D)

enum class CaptureUiPhase { Preparing, Recording, Analyzing }

/** Presentation only: the caller owns the capture state, timing and message. */
@Composable
fun CaptureScreen(phase: CaptureUiPhase, remainingSeconds: Int, elapsedSeconds: Int, userName: String?, message: String?, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.White)) {
        val wide = maxWidth >= 600.dp
        val availableHeight = maxHeight
        var headingHeightPx by remember { mutableIntStateOf(0) }
        val headingHeight = with(LocalDensity.current) { headingHeightPx.toDp() }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp)) {
            Text(when (phase) {
                CaptureUiPhase.Preparing -> "準備"
                CaptureUiPhase.Recording -> "撮影中… 残り${remainingSeconds.coerceAtLeast(0)}秒"
                CaptureUiPhase.Analyzing -> "分析中…"
            }, modifier = Modifier.onSizeChanged { headingHeightPx = it.height }, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            if (wide) {
                // Keep the face centered in the available screen height, independent of message length.
                val faceHeight = (availableHeight - (48.dp + headingHeight) * 2).coerceAtLeast(216.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    FaceMark(Modifier.weight(1f).height(faceHeight))
                    CaptureContent(phase, elapsedSeconds, userName, message, onStart, onCancel, Modifier.weight(1.4f), faceHeight)
                }
            } else {
                FaceMark(Modifier.fillMaxWidth().height(216.dp))
                Spacer(Modifier.height(24.dp))
                CaptureContent(phase, elapsedSeconds, userName, message, onStart, onCancel, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FaceMark(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(176.dp)) {
            val w = size.width
            drawCircle(Blue, radius = w * .075f, center = Offset(w * .25f, w * .3f))
            drawCircle(Blue, radius = w * .075f, center = Offset(w * .75f, w * .3f))
            drawArc(Blue, startAngle = 25f, sweepAngle = 130f, useCenter = false,
                topLeft = Offset(w * .2f, w * .36f), size = androidx.compose.ui.geometry.Size(w * .6f, w * .4f),
                style = Stroke(width = w * .06f, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun CaptureContent(phase: CaptureUiPhase, elapsedSeconds: Int, userName: String?, message: String?, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier, centerHeight: Dp? = null) {
    var bubbleHeightPx by remember { mutableIntStateOf(0) }
    val bubbleHeight = with(LocalDensity.current) { bubbleHeightPx.toDp() }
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
        if (centerHeight != null && bubbleHeightPx > 0) {
            Spacer(Modifier.height(((centerHeight - bubbleHeight) / 2).coerceAtLeast(0.dp)))
        }
        Box(Modifier.fillMaxWidth().height(440.dp).onSizeChanged { bubbleHeightPx = it.height }.border(1.5.dp, Ink, RoundedCornerShape(20.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacity.value }.verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                val status = when (displayedPhase) {
                    CaptureUiPhase.Preparing -> "顔はまっすぐ\nリラックスしてね\n\n準備ができたら\nStartボタンを押してね"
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
        if (phase != CaptureUiPhase.Analyzing) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = if (phase == CaptureUiPhase.Recording) onCancel else onStart, colors = ButtonDefaults.buttonColors(containerColor = Blue), modifier = Modifier.heightIn(min = 56.dp)) {
                Text(if (phase == CaptureUiPhase.Recording) "中断" else "Start", fontSize = 20.sp, modifier = Modifier.padding(horizontal = 24.dp))
            }
        }
    }
}
