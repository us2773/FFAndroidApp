package com.example.ffandroidapp.ui.capture

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF087BAF)
private val Ink = Color(0xFF102D3D)

/** Presentation only: the caller owns the capture state, timing and message. */
@Composable
fun CaptureScreen(recording: Boolean, remainingSeconds: Int, message: String?, onStart: () -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.White)) {
        val wide = maxWidth >= 600.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp)) {
            Text(if (recording) "撮影中… 残り${remainingSeconds.coerceAtLeast(0)}秒" else "準備", color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            if (wide) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    FaceMark(Modifier.weight(1f))
                    CaptureContent(recording, message, onStart, Modifier.weight(1.4f))
                }
            } else {
                FaceMark(Modifier.fillMaxWidth())
                Spacer(Modifier.height(24.dp))
                CaptureContent(recording, message, onStart, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun FaceMark(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(132.dp)) {
            val w = size.width
            drawCircle(Blue, radius = w * .055f, center = Offset(w * .32f, w * .38f))
            drawCircle(Blue, radius = w * .055f, center = Offset(w * .68f, w * .38f))
            drawLine(Blue, Offset(w * .35f, w * .68f), Offset(w * .65f, w * .68f), strokeWidth = w * .045f, cap = StrokeCap.Round)
            drawCircle(Blue, radius = w * .46f, style = Stroke(width = w * .035f))
        }
    }
}

@Composable
private fun CaptureContent(recording: Boolean, message: String?, onStart: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.End) {
        Box(Modifier.fillMaxWidth().border(1.5.dp, Ink, RoundedCornerShape(20.dp)).padding(24.dp)) {
            Text(if (recording) message ?: "撮影が終わるまで、そのままでいてね。" else "顔はまっすぐ\nリラックスしてね\n\n準備ができたら\nStartボタンを押してね", color = Ink, fontSize = 20.sp, lineHeight = 30.sp)
        }
        if (!recording) {
            Spacer(Modifier.height(20.dp))
            Button(onClick = onStart, colors = ButtonDefaults.buttonColors(containerColor = Blue), modifier = Modifier.heightIn(min = 56.dp)) {
                Text("Start", fontSize = 20.sp, modifier = Modifier.padding(horizontal = 24.dp))
            }
        }
    }
}
