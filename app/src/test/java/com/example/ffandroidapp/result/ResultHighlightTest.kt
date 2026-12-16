package com.example.ffandroidapp.result

import com.example.ffandroidapp.ui.common.FaceHighlight
import com.example.ffandroidapp.ui.result.featureHighlight
import com.example.ffandroidapp.ui.result.ResultFeature
import com.example.ffandroidapp.ui.result.ResultPage
import com.example.ffandroidapp.ui.result.visibleResultFeatures
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultHighlightTest {
    @Test fun `known features highlight their face region and unknown features do not`() {
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU45_trend_mean"))
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU05_trend_mean"))
        assertEquals(FaceHighlight.Mouth, featureHighlight("AU15_trend_mean"))
        assertEquals(FaceHighlight.Mouth, featureHighlight("AU26_peakfreq"))
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU02_trend_mean"))
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU04_trend_mean"))
        assertEquals(FaceHighlight.Eyes, featureHighlight("AU01_peakfreq"))
        assertEquals(FaceHighlight.None, featureHighlight("unknown"))
    }

    @Test fun `comparison hides null descriptions but initial results keep feature IDs`() {
        val features = listOf(ResultFeature("AU05_trend_mean", null, 0.35, 0.45), ResultFeature("AU14_trend_mean", "説明", 0.1, 0.2))
        assertEquals(listOf("AU14_trend_mean"), visibleResultFeatures(ResultPage("比較", features)).map { it.id })
        assertEquals(features, visibleResultFeatures(ResultPage("初回", features, initial = true)))
    }
}
