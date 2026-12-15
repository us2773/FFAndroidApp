package com.example.ffandroidapp.capture

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

internal fun featureScales(pitch: Float): Pair<Float, Float> {
    val normalized = (pitch / 30f).coerceIn(-1f, 1f)
    return (1f - normalized.coerceAtLeast(0f) * .25f) to
        (1f + normalized.coerceAtMost(0f) * .25f)
}
internal fun eyePositionX(faceLeft: Float, diameter: Float, normalPosition: Float, eyeScale: Float): Float =
    faceLeft + diameter * (.5f + (normalPosition - .5f) * eyeScale)

@Composable
internal fun FaceGuideIcon(state: UIState, modifier: Modifier = Modifier, colorOverride: Color? = null) {
    val yaw = animateFloatAsState(state.yaw, label = "yaw").value
    val pitch = animateFloatAsState(state.pitch, label = "pitch").value
    val roll = animateFloatAsState(state.roll, label = "roll").value
    val (eyeScale, mouthScale) = featureScales(pitch)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.sizeIn(maxWidth = 275.dp, maxHeight = 275.dp).fillMaxSize().graphicsLayer {
            rotationX = pitch
            rotationY = -yaw
            rotationZ = roll
            cameraDistance = 250f * density
        }) {
            val color = colorOverride ?: if (state.abnormal) Color(0xFFC62828) else Color(0xFF087BAF)
            val unit = minOf(size.width, size.height)
            val diameter = unit * when {
                state.display == FaceDisplay.DISTANT -> .36f
                state.close -> .85f
                state.display == FaceDisplay.MULTIPLE -> .53f
                else -> .64f
            }
            fun face(cx: Float, cy: Float) {
                    val left = cx - diameter / 2f
                    val top = cy - diameter / 2f
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(diameter * .025f, diameter * .025f))
                    val wholeDotted = state.display == FaceDisplay.MISSING || state.display == FaceDisplay.UNKNOWN
                    fun eye(x: Float, part: FacePart) {
                        val center = Offset(eyePositionX(left, diameter, x, eyeScale), top + diameter * .30f)
                        drawCircle(color, diameter * .075f * eyeScale, center,
                            style = if (wholeDotted || part in state.hiddenParts) Stroke(width = diameter * .025f * eyeScale, pathEffect = dashes) else androidx.compose.ui.graphics.drawscope.Fill)
                    }
                    eye(.25f, FacePart.LEFT_EYE)
                    eye(.75f, FacePart.RIGHT_EYE)
                    val mouthTop = top + diameter * if (state.abnormal) .58f else .36f
                    val arcLeft = left + diameter * .2f
                    val arcWidth = diameter * .6f
                    val arcHeight = diameter * .4f
                    val start = if (state.abnormal) 205f else 25f
                    val centerLine = android.graphics.Path().apply {
                        addArc(android.graphics.RectF(arcLeft, mouthTop, arcLeft + arcWidth, mouthTop + arcHeight), start, 130f)
                    }
                    val outline = android.graphics.Path()
                    android.graphics.Paint().apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = diameter * .06f
                        strokeCap = android.graphics.Paint.Cap.ROUND
                        getFillPath(centerLine, outline)
                    }
                    val mouth = outline.asComposePath()
                    // Clip each mouth half independently to show its dotted state.
                    for (side in listOf(Edge.LEFT, Edge.RIGHT)) {
                        val part = if (side == Edge.LEFT) FacePart.LEFT_MOUTH else FacePart.RIGHT_MOUTH
                        clipRect(
                            left = if (side == Edge.LEFT) left else cx,
                            top = top,
                            right = if (side == Edge.LEFT) cx else left + diameter,
                            bottom = top + diameter
                        ) {
                            scale(mouthScale, pivot = Offset(cx, mouthTop + diameter * .2f)) {
                                drawPath(mouth, color,
                                    style = if (wholeDotted || part in state.hiddenParts)
                                        Stroke(width = diameter * .025f, pathEffect = dashes)
                                    else androidx.compose.ui.graphics.drawscope.Fill)
                            }
                        }
                    }
            }
            if (state.display == FaceDisplay.MULTIPLE) {
                face(size.width * .42f, size.height * .42f)
                face(size.width * .60f, size.height * .60f)
            } else {
                face(size.width / 2f, size.height / 2f)
            }
        }
    }
}
