package com.example.ffandroidapp.ui.waiting

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Blue = Color(0xFF087BAF)
private val Ink = Color(0xFF102D3D)

// Temporary demo text; the caller can supply a server-generated message later.
const val DemoAnalysisMessage = "表情は、体調や気分によって少しずつ変化することがあります。\n日々の記録を振り返ると、自分の変化に気づくきっかけになるかもしれません。\n結果が出るまで、少しお待ちください。"

@Composable
fun AnalysisWaitingScreen(message: String, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.White)) {
        val wide = maxWidth >= 600.dp
        val availableHeight = maxHeight
        var headingHeightPx by remember { mutableIntStateOf(0) }
        val headingHeight = with(LocalDensity.current) { headingHeightPx.toDp() }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text("分析中…", modifier = Modifier.onSizeChanged { headingHeightPx = it.height }, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            if (wide) {
                val contentHeight = (availableHeight - (48.dp + headingHeight) * 2).coerceAtLeast(216.dp)
                Row(Modifier.fillMaxWidth().heightIn(min = contentHeight), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    WaitingFace(Modifier.weight(1f))
                    MessagePanel(message, Modifier.weight(1.4f))
                }
            } else {
                WaitingFace(Modifier.fillMaxWidth().height(216.dp))
                Spacer(Modifier.height(24.dp))
                MessagePanel(message, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun WaitingFace(modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(176.dp)) {
            val w = size.width
            drawCircle(Blue, radius = w * .075f, center = Offset(w * .25f, w * .3f))
            drawCircle(Blue, radius = w * .075f, center = Offset(w * .75f, w * .3f))
            drawArc(Blue, startAngle = 25f, sweepAngle = 130f, useCenter = false,
                topLeft = Offset(w * .2f, w * .36f), size = Size(w * .6f, w * .4f),
                style = Stroke(width = w * .06f, cap = StrokeCap.Round))
        }
    }
}

@Composable
private fun MessagePanel(message: String, modifier: Modifier = Modifier) {
    Box(modifier.heightIn(min = 220.dp).border(1.5.dp, Ink, RoundedCornerShape(20.dp)).padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message.replace(Regex("。(?=[^\\n])"), "。\n"), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = Ink, fontSize = 20.sp, lineHeight = 30.sp)
    }
}
