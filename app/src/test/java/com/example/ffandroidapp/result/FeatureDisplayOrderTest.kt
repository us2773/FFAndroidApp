package com.example.ffandroidapp.result

import com.example.ffandroidapp.ui.result.ResultFeature
import com.example.ffandroidapp.ui.result.ResultPage
import com.example.ffandroidapp.ui.result.defaultFeatureDisplayOrder
import com.example.ffandroidapp.ui.result.visibleResultFeatures
import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureDisplayOrderTest {
    private fun feature(id: String, description: String? = "説明") = ResultFeature(id, description, 1.0, 2.0)

    @Test fun `initial and comparison use agreed top to bottom order`() {
        val input = defaultFeatureDisplayOrder.reversed().map { feature(it) }
        for (initial in listOf(false, true)) {
            assertEquals(defaultFeatureDisplayOrder, visibleResultFeatures(ResultPage("結果", input, initial)).map { it.id })
        }
    }

    @Test fun `unknown features retain their input order after known features`() {
        val input = listOf(feature("new-b"), feature("AU15_trend_mean"), feature("new-a"), feature("AU01_peakfreq"))
        assertEquals(listOf("AU01_peakfreq", "AU15_trend_mean", "new-b", "new-a"), visibleResultFeatures(ResultPage("比較", input)).map { it.id })
    }

    @Test fun `replacement order works with comparison filtering`() {
        val input = listOf(feature("a"), feature("b", null), feature("c"))
        assertEquals(listOf("c", "a"), visibleResultFeatures(ResultPage("比較", input), listOf("c", "b", "a")).map { it.id })
        assertEquals(listOf("c", "b", "a"), visibleResultFeatures(ResultPage("初回", input, initial = true), listOf("c", "b", "a")).map { it.id })
    }
}
