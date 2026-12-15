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

internal const val PREVIEW_WIDTH_FRACTION = .5f
internal const val PREVIEW_HEIGHT_FRACTION = .6f
internal fun previewCropAspect(imageWidth: Int, imageHeight: Int): Float =
    if (imageWidth > 1 && imageHeight > 1)
        imageWidth.toFloat() / imageHeight * (PREVIEW_WIDTH_FRACTION / PREVIEW_HEIGHT_FRACTION)
    else 5f / 8f

@Composable
internal fun CameraToggle(showPreview: Boolean, onToggle: () -> Unit) {
    OutlinedButton(onClick = onToggle, contentPadding = PaddingValues(horizontal = 8.dp)) {
        Text(if (showPreview) "顔アイコンを映す" else "カメラ画面を映す", fontSize = 14.sp, maxLines = 1)
    }
}

/** Rotates to the edge, swaps faces while invisible, then rotates back. */
@Composable
internal fun CameraFlipFace(
    state: UIState,
    showPreview: Boolean,
    previewView: PreviewView,
    imageWidth: Int,
    imageHeight: Int,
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
        if (displayedPreview) {
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val ratio = previewCropAspect(imageWidth, imageHeight)
                val cropWidth = minOf(maxWidth, maxHeight * ratio)
                val cropHeight = cropWidth / ratio
                Box(Modifier.size(cropWidth, cropHeight).clipToBounds().background(Color.Black),
                    contentAlignment = Alignment.Center) {
                    AndroidView(factory = { previewView }, modifier = Modifier.requiredSize(
                        cropWidth / PREVIEW_WIDTH_FRACTION, cropHeight / PREVIEW_HEIGHT_FRACTION))
                    if (previewError != null) Text(previewError, color = Color.White, fontSize = 14.sp)
                }
            }
        } else FaceGuideIcon(state, Modifier.fillMaxSize())
    }
}
