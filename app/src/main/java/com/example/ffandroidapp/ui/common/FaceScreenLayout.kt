package com.example.ffandroidapp.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Shared geometry keeps the face centered in the same place across capture screens. */
@Composable
internal fun FaceScreenLayout(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    footerAction: (@Composable () -> Unit)? = null,
    face: @Composable (Modifier) -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Color.White)) {
        val wide = maxWidth >= 600.dp
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment = Alignment.CenterStart) {
                Text(title, color = Color(0xFF102D3D), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (wide) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        face(Modifier.weight(1f).fillMaxHeight())
                        content(Modifier.weight(1.4f).fillMaxHeight())
                    }
                } else {
                    val faceHeight = minOf(275.dp, maxHeight * .4f)
                    Column(Modifier.fillMaxSize()) {
                        face(Modifier.fillMaxWidth().height(faceHeight))
                        Spacer(Modifier.height(12.dp))
                        content(Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
            Row(Modifier.fillMaxWidth().height(72.dp), verticalAlignment = Alignment.Bottom) {
                if (onBack != null) BackButton(onClick = onBack)
                else if (footerAction != null) Spacer(Modifier.width(120.dp))
                if (footerAction != null) {
                    Spacer(Modifier.width(12.dp))
                    footerAction()
                }
            }
        }
    }
}
