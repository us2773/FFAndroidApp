package com.example.ffandroidapp.capture

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceGuideStateTest {
    private val face = FaceState(FacePresence.ONE, yaw = 0f, pitch = 0f, roll = 0f,
        distant = false, outside = emptySet(), hiddenParts = emptySet())

    @Test fun prioritiesIgnoreHiddenValues() {
        assertEquals(UIState(FaceDisplay.MULTIPLE, abnormal = true),
            projectFaceState(face.copy(presence = FacePresence.MULTIPLE, distant = true, yaw = 90f)))
        val distant = projectFaceState(face.copy(distant = true, yaw = 80f, outside = setOf(Edge.LEFT)))
        assertEquals(UIState(FaceDisplay.DISTANT, abnormal = true), distant)
        assertEquals(distant, projectFaceState(face.copy(distant = true, yaw = -12f)))
        assertEquals(UIState(FaceDisplay.MISSING, abnormal = true),
            projectFaceState(face.copy(presence = FacePresence.NONE)))
    }

    @Test fun anglesAreClampedAndCloseCombinesEdges() {
        val result = projectFaceState(face.copy(yaw = 40f, pitch = -20f, roll = 60f,
            outside = setOf(Edge.TOP, Edge.BOTTOM), hiddenParts = setOf(FacePart.LEFT_EYE)))
        assertEquals(60f, result.yaw)
        assertEquals(-30f, result.pitch)
        assertEquals(30f, result.roll)
        assertEquals(true, result.abnormal)
        assertEquals(true, result.close)
        assertEquals(setOf(FacePart.LEFT_EYE), result.hiddenParts)
    }

    @Test fun outsideUsesMirroredPreviewAndMargin() {
        assertEquals(setOf(Edge.TOP, Edge.LEFT), outsideEdges(listOf(Marker(960f, 30f)), 1000, 800))
        assertEquals(setOf(Edge.BOTTOM, Edge.RIGHT), outsideEdges(listOf(Marker(40f, 770f)), 1000, 800))
        assertEquals(null, outsideEdges(emptyList(), 1000, 800))
    }

    @Test fun eachOutOfBoundsQuadrantHidesOnlyItsOwnPart() {
        assertEquals(setOf(FacePart.LEFT_EYE), hiddenFaceParts(listOf(Marker(960f, 100f)), 1000, 800, 500f, 400f))
        assertEquals(setOf(FacePart.LEFT_MOUTH), hiddenFaceParts(listOf(Marker(960f, 700f)), 1000, 800, 500f, 400f))
        assertEquals(setOf(FacePart.RIGHT_EYE), hiddenFaceParts(listOf(Marker(40f, 100f)), 1000, 800, 500f, 400f))
        assertEquals(setOf(FacePart.RIGHT_MOUTH), hiddenFaceParts(listOf(Marker(40f, 700f)), 1000, 800, 500f, 400f))
        assertEquals(emptySet<FacePart>(), hiddenFaceParts(listOf(Marker(500f, 400f)), 1000, 800, 500f, 400f))
        assertEquals(null, hiddenFaceParts(emptyList(), 1000, 800, 500f, 400f))
    }

    @Test fun briefChangeDoesNotReachDisplay() {
        val stabilizer = UIStateStabilizer(300)
        val good = projectFaceState(face)
        val bad = projectFaceState(face.copy(yaw = 40f))
        stabilizer.update(good, 0)
        assertEquals(good, stabilizer.update(good, 300))
        assertEquals(good, stabilizer.update(bad, 400))
        assertEquals(good, stabilizer.update(good, 500))
        assertEquals(good, stabilizer.update(bad, 600))
        assertEquals(bad, stabilizer.update(bad, 900))
    }

    @Test fun staleDetectionForcesMissingAndCanRecover() {
        val stabilizer = UIStateStabilizer(300)
        val missing = UIState(FaceDisplay.MISSING, abnormal = true)
        val good = projectFaceState(face)
        stabilizer.force(missing)
        assertEquals(missing, stabilizer.update(good, 100))
        assertEquals(good, stabilizer.update(good, 400))
    }
}
