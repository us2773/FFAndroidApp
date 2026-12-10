package com.example.ffandroidapp.result

import com.example.ffandroidapp.ui.common.FaceHighlight
import com.example.ffandroidapp.ui.result.featureHighlight
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultHighlightTest {
    @Test fun `known features highlight their face region and unknown features do not`() {
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU45_trend_mean"))
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU05_trend_mean"))
        assertEquals(FaceHighlight.Mouth, featureHighlight("AU15_trend_mean"))
        assertEquals(FaceHighlight.Mouth, featureHighlight("AU26_peakfreq"))
        assertEquals(FaceHighlight.None, featureHighlight("AU02_trend_mean"))
        assertEquals(FaceHighlight.None, featureHighlight("unknown"))
    }
}
