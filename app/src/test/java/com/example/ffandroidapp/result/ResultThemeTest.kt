package com.example.ffandroidapp.result

import androidx.compose.ui.graphics.Color
import com.example.ffandroidapp.ui.result.ResultMode
import com.example.ffandroidapp.ui.result.resultBorderColor
import com.example.ffandroidapp.ui.result.resultHighlightColor
import org.junit.Assert.assertEquals
import org.junit.Test

class ResultThemeTest {
    @Test fun `comparison mode selects the expected highlight and border colors`() {
        assertEquals(Color(0xFF279ACB), resultHighlightColor(ResultMode.Previous))
        assertEquals(Color(0xFF279ACB), resultBorderColor(ResultMode.Previous))
        assertEquals(Color(0xFF5BAA45), resultHighlightColor(ResultMode.Baseline))
        assertEquals(Color(0xFF5BAA45), resultBorderColor(ResultMode.Baseline))
    }
}
