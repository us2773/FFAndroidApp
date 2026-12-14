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
}
