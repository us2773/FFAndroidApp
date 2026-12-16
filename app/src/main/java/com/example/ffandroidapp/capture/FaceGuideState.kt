package com.example.ffandroidapp.capture

enum class Edge { TOP, BOTTOM, LEFT, RIGHT }
enum class FacePart { LEFT_EYE, RIGHT_EYE, LEFT_MOUTH, RIGHT_MOUTH }
enum class FacePresence { LOADING, NONE, ONE, MULTIPLE, ERROR }
data class FaceState(
    val presence: FacePresence = FacePresence.LOADING,
    val yaw: Float? = null,
    val pitch: Float? = null,
    val roll: Float? = null,
    val distant: Boolean? = null,
    val outside: Set<Edge>? = null,
    val hiddenParts: Set<FacePart>? = null
)

enum class FaceDisplay { UNKNOWN, MISSING, MULTIPLE, DISTANT, FACE }
enum class FaceGuidance {
    UNKNOWN, FACE_NOT_DETECTED, MULTIPLE_FACES, MOVE_CLOSER, MOVE_FARTHER_AWAY,
    FACE_OUT_OF_FRAME, FACE_FORWARD, STRAIGHTEN_HEAD, READY
}
data class UIState(
    val display: FaceDisplay = FaceDisplay.UNKNOWN,
    val guidance: FaceGuidance = FaceGuidance.UNKNOWN,
    val abnormal: Boolean = false,
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val roll: Float = 0f,
    val hiddenParts: Set<FacePart> = emptySet(),
    val close: Boolean = false
)

internal fun outsideEdges(points: List<Marker>, width: Int, height: Int): Set<Edge>? {
    if (points.isEmpty() || width <= 0 || height <= 0) return null
    return buildSet {
        if (points.any { it.y < height * .05f }) add(Edge.TOP)
        if (points.any { it.y > height * .95f }) add(Edge.BOTTOM)
        // The front camera preview is mirrored horizontally.
        if (points.any { it.x > width * .95f }) add(Edge.LEFT)
        if (points.any { it.x < width * .05f }) add(Edge.RIGHT)
    }
}

internal fun hiddenFaceParts(points: List<Marker>, width: Int, height: Int, centerX: Float, centerY: Float): Set<FacePart>? {
    if (points.isEmpty() || width <= 0 || height <= 0) return null
    return buildSet {
        points.filter { it.x < width * .05f || it.x > width * .95f ||
            it.y < height * .05f || it.y > height * .95f }.forEach { point ->
            // Front camera is mirrored: the image's right side appears on the left.
            val left = point.x > centerX
            val upper = point.y < centerY
            add(when {
                left && upper -> FacePart.LEFT_EYE
                left -> FacePart.LEFT_MOUTH
                upper -> FacePart.RIGHT_EYE
                else -> FacePart.RIGHT_MOUTH
            })
        }
    }
}

internal fun projectFaceState(face: FaceState): UIState {
    when (face.presence) {
        FacePresence.LOADING, FacePresence.ERROR -> return UIState()
        FacePresence.NONE -> return UIState(display = FaceDisplay.MISSING, guidance = FaceGuidance.FACE_NOT_DETECTED, abnormal = true)
        FacePresence.MULTIPLE -> return UIState(display = FaceDisplay.MULTIPLE, guidance = FaceGuidance.MULTIPLE_FACES, abnormal = true)
        FacePresence.ONE -> Unit
    }
    if (face.distant == true) return UIState(display = FaceDisplay.DISTANT, guidance = FaceGuidance.MOVE_CLOSER, abnormal = true)
    if (face.distant == null || face.outside == null || face.hiddenParts == null ||
        face.yaw == null || face.pitch == null || face.roll == null ||
        !face.yaw.isFinite() || !face.pitch.isFinite() || !face.roll.isFinite()) return UIState()
    val outside = face.outside
    val close = (Edge.TOP in outside && Edge.BOTTOM in outside) ||
        (Edge.LEFT in outside && Edge.RIGHT in outside)
    val guidance = when {
        close -> FaceGuidance.MOVE_FARTHER_AWAY
        outside.isNotEmpty() -> FaceGuidance.FACE_OUT_OF_FRAME
        kotlin.math.abs(face.yaw) > 30f || kotlin.math.abs(face.pitch) > 15f -> FaceGuidance.FACE_FORWARD
        kotlin.math.abs(face.roll) > 30f -> FaceGuidance.STRAIGHTEN_HEAD
        else -> FaceGuidance.READY
    }
    return UIState(
        display = FaceDisplay.FACE,
        guidance = guidance,
        abnormal = guidance != FaceGuidance.READY,
        yaw = face.yaw.coerceIn(-30f, 30f) * 2f,
        pitch = face.pitch.coerceIn(-15f, 15f) * 2f,
        roll = face.roll.coerceIn(-30f, 30f),
        hiddenParts = face.hiddenParts,
        close = close
    )
}

// Keep transient changes in presentation category out of the UI state.
internal class UIStateStabilizer(private val delayMs: Long = 300L) {
    private var current = UIState()
    private var pending: UIState? = null
    private var pendingSince = 0L
    fun reset() {
        current = UIState()
        pending = null
    }
    fun force(value: UIState) {
        current = value
        pending = null
    }

    private fun category(value: UIState) = value.copy(yaw = 0f, pitch = 0f, roll = 0f)

    fun update(candidate: UIState, nowMs: Long): UIState {
        if (category(candidate) == category(current)) {
            pending = null
            current = candidate
        } else {
            if (pending == null || category(pending!!) != category(candidate)) {
                pending = candidate
                pendingSince = nowMs
            } else if (nowMs - pendingSince >= delayMs) {
                current = candidate
                pending = null
            }
        }
        return current
    }
}
