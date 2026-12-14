package com.example.ffandroidapp.capture

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceGuideVerdictTest {
    @Test fun angleThresholdAndUnknown() {
        assertEquals(Verdict.OK, angleVerdict(-30f))
        assertEquals(Verdict.OK, angleVerdict(30f))
        assertEquals(Verdict.NG, angleVerdict(-30.1f))
        assertEquals(Verdict.NG, angleVerdict(30.1f))
        assertEquals(Verdict.UNKNOWN, angleVerdict(null))
        assertEquals(Verdict.UNKNOWN, angleVerdict(Float.NaN))
    }

    @Test fun widthRatioThresholdAndUnknown() {
        assertEquals(Verdict.OK, sizeVerdict(200, 1000))
        assertEquals(Verdict.NG, sizeVerdict(199, 1000))
        assertEquals(Verdict.UNKNOWN, sizeVerdict(null, 1000))
        assertEquals(Verdict.UNKNOWN, sizeVerdict(50, 0))
    }

    @Test fun pitchThreshold() {
        assertEquals(Verdict.OK, angleVerdict(-15f, 15f))
        assertEquals(Verdict.OK, angleVerdict(15f, 15f))
        assertEquals(Verdict.NG, angleVerdict(-15.1f, 15f))
        assertEquals(Verdict.NG, angleVerdict(15.1f, 15f))
    }

    @Test fun ovalRequiresFivePercentMargin() {
        assertEquals(Verdict.OK, ovalVerdict(listOf(Marker(50f, 40f), Marker(950f, 760f)), 1000, 800))
        assertEquals(Verdict.NG, ovalVerdict(listOf(Marker(49f, 400f)), 1000, 800))
        assertEquals(Verdict.NG, ovalVerdict(listOf(Marker(951f, 400f)), 1000, 800))
        assertEquals(Verdict.NG, ovalVerdict(listOf(Marker(500f, 39f)), 1000, 800))
        assertEquals(Verdict.NG, ovalVerdict(listOf(Marker(500f, 761f)), 1000, 800))
        assertEquals(Verdict.UNKNOWN, ovalVerdict(emptyList(), 1000, 800))
        assertEquals(Verdict.UNKNOWN, ovalVerdict(listOf(Marker(1f, 1f)), 0, 800))
    }
}
