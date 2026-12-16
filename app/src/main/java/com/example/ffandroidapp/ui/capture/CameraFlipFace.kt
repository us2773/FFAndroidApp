package com.example.ffandroidapp.ui.capture

import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ffandroidapp.capture.FaceGuideIcon
import com.example.ffandroidapp.capture.UIState

internal const val PREVIEW_WIDTH_FRACTION = .6f
internal const val PREVIEW_HEIGHT_FRACTION = .7f
internal fun previewCropAspect(sourceAspect: Float?): Float =
    (sourceAspect?.takeIf { it.isFinite() && it > 0f } ?: .75f) *
        (PREVIEW_WIDTH_FRACTION / PREVIEW_HEIGHT_FRACTION)

@Composable
internal fun CameraToggle(showPreview: Boolean, onToggle: () -> Unit) {
    OutlinedButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(if (showPreview) "顔アイコンを映す" else "カメラ画面を映す", color = Color(0xFF087BAF), fontSize = 14.sp, maxLines = 1)
    }
}

/** Rotates to the edge, swaps faces while invisible, then rotates back. */
@Composable
internal fun CameraFlipFace(
    state: UIState,
    showPreview: Boolean,
    previewView: PreviewView,
    previewAspect: Float?,
    previewError: String?,
    modifier: Modifier = Modifier
) {
    var displayedPreview by remember { mutableStateOf(showPreview) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(showPreview) {
        if (showPreview != displayedPreview) {
            rotation.animateTo(90f, tween(220))
            displayedPreview = showPreview
            rotation.snapTo(-90f)
        }
        rotation.animateTo(0f, tween(220))
    }
    Box(modifier.graphicsLayer {
        rotationY = rotation.value
        cameraDistance = 800f * density
    }, contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.fillMaxSize().graphicsLayer {
            alpha = if (displayedPreview) 1f else 0f
        }, contentAlignment = Alignment.Center) {
                val ratio = previewCropAspect(previewAspect)
                val cropWidth = minOf(maxWidth, maxHeight * ratio)
                val cropHeight = cropWidth / ratio
                Box(Modifier.size(cropWidth, cropHeight).clipToBounds().background(Color.Black),
                    contentAlignment = Alignment.Center) {
                    AndroidView(factory = { previewView }, modifier = Modifier.requiredSize(
                        cropWidth / PREVIEW_WIDTH_FRACTION, cropHeight / PREVIEW_HEIGHT_FRACTION))
                    if (previewError != null) Text(previewError, color = Color.White, fontSize = 14.sp)
                }
        }
        if (!displayedPreview) FaceGuideIcon(state, Modifier.fillMaxSize())
    }
}
