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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

@Composable
internal fun FaceGuideIcon(state: UIState, modifier: Modifier = Modifier) {
    val yaw = animateFloatAsState(state.yaw, label = "yaw").value
    val pitch = animateFloatAsState(state.pitch, label = "pitch").value
    val roll = animateFloatAsState(state.roll, label = "roll").value
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val color = if (state.abnormal) Color(0xFFC62828) else Color(0xFF087BAF)
            val unit = minOf(size.width, size.height)
            val diameter = unit * when {
                state.display == FaceDisplay.DISTANT -> .36f
                state.close -> .85f
                state.display == FaceDisplay.MULTIPLE -> .53f
                else -> .64f
            }
            fun face(cx: Float, cy: Float, angle: Float, eyeShift: Float, verticalShift: Float) {
                rotate(angle, Offset(cx, cy)) {
                    val left = cx - diameter / 2f
                    val top = cy - diameter / 2f
                    val dashes = PathEffect.dashPathEffect(floatArrayOf(diameter * .025f, diameter * .025f))
                    val wholeDotted = state.display == FaceDisplay.MISSING || state.display == FaceDisplay.UNKNOWN
                    fun dotted(edge: Edge) = wholeDotted || edge in state.outside
                    fun eye(x: Float, side: Edge) {
                        val center = Offset(left + diameter * x + eyeShift, top + diameter * .30f + verticalShift)
                        val dashed = dotted(Edge.TOP) || dotted(side)
                        drawCircle(color, diameter * .075f, center,
                            style = if (dashed) Stroke(width = diameter * .025f, pathEffect = dashes) else androidx.compose.ui.graphics.drawscope.Fill)
                    }
                    eye(.25f, Edge.LEFT)
                    eye(.75f, Edge.RIGHT)
                    val mouthTop = top + diameter * if (state.abnormal) .58f else .36f
                    // Clip each side separately so left and right can be dotted independently.
                    for (side in listOf(Edge.LEFT, Edge.RIGHT)) {
                        val dashed = dotted(Edge.BOTTOM) || dotted(side)
                        clipRect(
                            left = if (side == Edge.LEFT) left else cx,
                            top = top,
                            right = if (side == Edge.LEFT) cx else left + diameter,
                            bottom = top + diameter
                        ) {
                            drawArc(color, if (state.abnormal) 205f else 25f, 130f, false,
                                topLeft = Offset(left + diameter * .2f + eyeShift, mouthTop + verticalShift),
                                size = Size(diameter * .6f, diameter * .4f),
                                style = Stroke(width = diameter * .06f, cap = StrokeCap.Round,
                                    pathEffect = if (dashed) dashes else null))
                        }
                    }
                }
            }
            if (state.display == FaceDisplay.MULTIPLE) {
                face(size.width * .42f, size.height * .42f, 0f, 0f, 0f)
                face(size.width * .60f, size.height * .60f, 0f, 0f, 0f)
            } else {
                face(size.width / 2f, size.height / 2f, -roll,
                    -yaw / 30f * diameter * .09f, -pitch / 15f * diameter * .05f)
            }
        }
    }
}
