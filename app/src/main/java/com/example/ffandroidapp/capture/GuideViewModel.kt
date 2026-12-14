package com.example.ffandroidapp.capture

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceLandmark
import kotlin.math.abs

enum class Verdict { OK, NG, UNKNOWN }
data class RowState(val name: String, val result: Verdict, val condition: String)
data class Marker(val x: Float, val y: Float)
internal fun angleVerdict(value: Float?, limit: Float = 30f): Verdict = when {
    value == null || !value.isFinite() -> Verdict.UNKNOWN
    abs(value) <= limit -> Verdict.OK
    else -> Verdict.NG
}
internal fun sizeVerdict(faceWidth: Int?, imageWidth: Int): Verdict = when {
    faceWidth == null || imageWidth <= 0 -> Verdict.UNKNOWN
    faceWidth.toFloat() / imageWidth >= 0.20f -> Verdict.OK
    else -> Verdict.NG
}
internal fun ovalVerdict(points: List<Marker>, width: Int, height: Int): Verdict = when {
    points.isEmpty() || width <= 0 || height <= 0 -> Verdict.UNKNOWN
    points.all { it.x >= width * 0.05f && it.x <= width * 0.95f &&
        it.y >= height * 0.05f && it.y <= height * 0.95f } -> Verdict.OK
    else -> Verdict.NG
}
data class GuideState(
    val rows: List<RowState> = emptyList(),
    val markers: List<Marker> = emptyList(),
    val width: Int = 1,
    val height: Int = 1,
    val message: String = "カメラを準備中"
)

class GuideViewModel : ViewModel() {
    var state by mutableStateOf(GuideState())
        private set
    var faceState by mutableStateOf(FaceState())
        private set
    var uiState by mutableStateOf(UIState())
        private set
    private val stabilizer = UIStateStabilizer()
    private var lastResultAt = SystemClock.elapsedRealtime()

    fun startMonitoring() {
        lastResultAt = SystemClock.elapsedRealtime()
    }

    fun checkForStaleResult(now: Long) {
        if (now - lastResultAt >= 1000L && faceState.presence != FacePresence.ERROR) {
            faceState = FaceState(presence = FacePresence.NONE)
            val missing = projectFaceState(faceState)
            stabilizer.force(missing)
            uiState = missing
            state = GuideState(message = "顔検出の更新を待っています", rows = unknownRows())
        }
    }

    fun error(message: String) {
        state = GuideState(message = message, rows = unknownRows())
        faceState = FaceState(presence = FacePresence.ERROR)
        stabilizer.reset()
        uiState = UIState()
    }

    fun update(faces: List<Face>, width: Int, height: Int) {
        lastResultAt = SystemClock.elapsedRealtime()
        val face = faces.singleOrNull()
        val oval = face?.getContour(FaceContour.FACE)?.points.orEmpty()
        faceState = FaceState(
            presence = when {
                faces.isEmpty() -> FacePresence.NONE
                faces.size > 1 -> FacePresence.MULTIPLE
                else -> FacePresence.ONE
            },
            yaw = face?.headEulerAngleY,
            pitch = face?.headEulerAngleX,
            roll = face?.headEulerAngleZ,
            distant = face?.let {
                when (sizeVerdict(it.boundingBox.width(), width)) {
                    Verdict.OK -> false
                    Verdict.NG -> true
                    Verdict.UNKNOWN -> null
                }
            },
            outside = outsideEdges(oval.map { Marker(it.x, it.y) }, width, height),
            hiddenParts = face?.let {
                hiddenFaceParts(oval.map { point -> Marker(point.x, point.y) }, width, height,
                    it.boundingBox.exactCenterX(), it.boundingBox.exactCenterY())
            }
        )
        uiState = stabilizer.update(projectFaceState(faceState), SystemClock.elapsedRealtime())
        val inside = ovalVerdict(oval.map { Marker(it.x, it.y) }, width, height)
        val rows = listOf(
            RowState("顔の検出", if (faces.isEmpty()) Verdict.NG else Verdict.OK, "顔を1つ以上検出"),
            RowState("顔の人数", if (faces.isEmpty()) Verdict.UNKNOWN else if (faces.size == 1) Verdict.OK else Verdict.NG, "顔を1つだけ検出"),
            RowState("左右の向き", angleVerdict(face?.headEulerAngleY), "正面から左右30°以内"),
            RowState("上下の向き", angleVerdict(face?.headEulerAngleX, 15f), "正面から上下15°以内"),
            RowState("顔の傾き", angleVerdict(face?.headEulerAngleZ), "左右の傾きが30°以内"),
            RowState("顔全体", inside, "顔の輪郭点が画像の各辺から5%内側の範囲内（検証用）"),
            RowState("顔の大きさ", sizeVerdict(face?.boundingBox?.width(), width), "顔の検出枠の幅が画像幅の20%以上"),
            RowState("輪郭の取得", if (face == null) Verdict.UNKNOWN else if (oval.isNotEmpty()) Verdict.OK else Verdict.NG, "顔の輪郭点を取得（遮蔽の判定ではない）")
        )
        val landmarkTypes = listOf(FaceLandmark.LEFT_EYE, FaceLandmark.RIGHT_EYE, FaceLandmark.NOSE_BASE,
            FaceLandmark.MOUTH_LEFT, FaceLandmark.MOUTH_RIGHT, FaceLandmark.MOUTH_BOTTOM,
            FaceLandmark.LEFT_CHEEK, FaceLandmark.RIGHT_CHEEK, FaceLandmark.LEFT_EAR, FaceLandmark.RIGHT_EAR)
        val points = faces.flatMap { f ->
            landmarkTypes.mapNotNull { f.getLandmark(it)?.position } +
                f.getContour(FaceContour.FACE)?.points.orEmpty()
        }.map { Marker(it.x, it.y) }
        state = GuideState(rows, points, width, height,
            "検出: ${faces.size}人  左右: ${face?.headEulerAngleY?.let { "%.1f".format(it) } ?: "-"}°  上下: ${face?.headEulerAngleX?.let { "%.1f".format(it) } ?: "-"}°  傾き: ${face?.headEulerAngleZ?.let { "%.1f".format(it) } ?: "-"}°")
    }
}

internal fun unknownRows() = listOf(
    "顔の検出" to "顔を1つ以上検出",
    "顔の人数" to "顔を1つだけ検出",
    "左右の向き" to "正面から左右30°以内",
    "上下の向き" to "正面から上下15°以内",
    "顔の傾き" to "左右の傾きが30°以内",
    "顔全体" to "顔の輪郭点が画像の各辺から5%内側の範囲内（検証用）",
    "顔の大きさ" to "顔の検出枠の幅が画像幅の20%以上",
    "輪郭の取得" to "顔の輪郭点を取得（遮蔽の判定ではない）"
).map { (name, condition) -> RowState(name, Verdict.UNKNOWN, condition) }

