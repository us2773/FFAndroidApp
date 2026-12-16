package com.example.ffandroidapp.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

enum class FaceHighlight { None, Eyes, Mouth }

@Composable
fun FaceMark(modifier: Modifier = Modifier, highlight: FaceHighlight? = null, highlightColor: Color = Color(0xFF087BAF)) {
    val dark = Color(0xFF102D3D)
    val eyes = if (highlight == null || highlight == FaceHighlight.Eyes) highlightColor else dark
    val mouth = if (highlight == null || highlight == FaceHighlight.Mouth) highlightColor else dark
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(176.dp)) {
            val w = size.width
            drawCircle(eyes, radius = w * .075f, center = Offset(w * .25f, w * .3f))
            drawCircle(eyes, radius = w * .075f, center = Offset(w * .75f, w * .3f))
            drawArc(mouth, startAngle = 25f, sweepAngle = 130f, useCenter = false,
                topLeft = Offset(w * .2f, w * .36f), size = Size(w * .6f, w * .4f),
                style = Stroke(width = w * .06f, cap = StrokeCap.Round))
        }
    }
}
