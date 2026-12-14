package com.example.ffandroidapp.capture

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp

@Composable
internal fun FaceGuideIcon(state: UIState, modifier: Modifier = Modifier) {
    val yaw = animateFloatAsState(state.yaw, label = "yaw").value
    val pitch = animateFloatAsState(state.pitch, label = "pitch").value
    val roll = animateFloatAsState(state.roll, label = "roll").value
    Box(modifier) {
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            rotationX = pitch
            rotationY = -yaw
            rotationZ = roll
            cameraDistance = 1000f * density
        }) {
            val color = if (state.abnormal) Color(0xFFC62828) else Color(0xFF087BAF)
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
                        if (!wholeDotted && part in state.hiddenParts) return
                        val center = Offset(left + diameter * x, top + diameter * .30f)
                        drawCircle(color, diameter * .075f, center,
                            style = if (wholeDotted) Stroke(width = diameter * .025f, pathEffect = dashes) else androidx.compose.ui.graphics.drawscope.Fill)
                    }
                    eye(.25f, FacePart.LEFT_EYE)
                    eye(.75f, FacePart.RIGHT_EYE)
                    val mouthTop = top + diameter * if (state.abnormal) .58f else .36f
                    // Clip each mouth half independently so a hidden half is not drawn.
                    for (side in listOf(Edge.LEFT, Edge.RIGHT)) {
                        val part = if (side == Edge.LEFT) FacePart.LEFT_MOUTH else FacePart.RIGHT_MOUTH
                        if (!wholeDotted && part in state.hiddenParts) continue
                        clipRect(
                            left = if (side == Edge.LEFT) left else cx,
                            top = top,
                            right = if (side == Edge.LEFT) cx else left + diameter,
                            bottom = top + diameter
                        ) {
                            drawArc(color, if (state.abnormal) 205f else 25f, 130f, false,
                                topLeft = Offset(left + diameter * .2f, mouthTop),
                                size = Size(diameter * .6f, diameter * .4f),
                                style = Stroke(width = diameter * .06f, cap = StrokeCap.Round,
                                    pathEffect = if (wholeDotted) dashes else null))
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
