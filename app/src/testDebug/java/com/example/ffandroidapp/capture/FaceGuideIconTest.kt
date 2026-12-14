package com.example.ffandroidapp.capture

import org.junit.Assert.assertEquals
import org.junit.Test

class FaceGuideIconTest {
    @Test fun pitchShrinksOnlyTheFartherFeature() {
        assertEquals(1f to 1f, featureScales(0f))
        assertEquals(.75f to 1f, featureScales(30f))
        assertEquals(1f to .75f, featureScales(-30f))
        assertEquals(.875f to 1f, featureScales(15f))
        assertEquals(1f to .875f, featureScales(-15f))
        assertEquals(.75f to 1f, featureScales(60f))
    }

    @Test fun eyesMoveSymmetricallyTowardFaceCenterAsTheyShrink() {
        assertEquals(25f, eyePositionX(0f, 100f, .25f, 1f), .001f)
        assertEquals(75f, eyePositionX(0f, 100f, .75f, 1f), .001f)
        assertEquals(31.25f, eyePositionX(0f, 100f, .25f, .75f), .001f)
        assertEquals(68.75f, eyePositionX(0f, 100f, .75f, .75f), .001f)
    }
}
