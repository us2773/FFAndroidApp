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
            Box(Modifier.fillMaxWidth().height(48.dp), contentAlignment = Alignment.Center) {
                Text(title, modifier = Modifier.offset(y = (-6).dp), color = Color(0xFF102D3D), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                if (onBack != null) BackButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart))
            }
            Spacer(Modifier.height(12.dp))
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (wide) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        face(Modifier.weight(1f).fillMaxHeight().padding(bottom = 72.dp))
                        content(Modifier.weight(1.4f).fillMaxHeight().padding(bottom = if (footerAction != null) 72.dp else 0.dp))
                    }
                } else {
                    val faceHeight = minOf(275.dp, (maxHeight - 72.dp).coerceAtLeast(0.dp) * .4f)
                    Column(Modifier.fillMaxSize()) {
                        face(Modifier.fillMaxWidth().height(faceHeight))
                        Spacer(Modifier.height(12.dp))
                        content(Modifier.weight(1f).fillMaxWidth().padding(bottom = if (footerAction != null) 72.dp else 0.dp))
                    }
                }
                if (footerAction != null) {
                    Box(Modifier.align(Alignment.BottomStart)) { footerAction() }
                }
            }
        }
    }
}
