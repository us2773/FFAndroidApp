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
        assertEquals(Verdict.OK, sizeVerdict(50, 1000))
        assertEquals(Verdict.NG, sizeVerdict(49, 1000))
        assertEquals(Verdict.UNKNOWN, sizeVerdict(null, 1000))
        assertEquals(Verdict.UNKNOWN, sizeVerdict(50, 0))
    }
}
