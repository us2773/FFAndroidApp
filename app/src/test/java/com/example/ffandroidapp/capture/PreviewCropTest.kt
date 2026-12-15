package com.example.ffandroidapp.capture

import com.example.ffandroidapp.ui.capture.PREVIEW_HEIGHT_FRACTION
import com.example.ffandroidapp.ui.capture.PREVIEW_WIDTH_FRACTION
import com.example.ffandroidapp.ui.capture.previewCropAspect
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewCropTest {
    @Test fun cropUsesHalfWidthAndThreeFifthsHeight() {
        assertEquals(.5f, PREVIEW_WIDTH_FRACTION, .0001f)
        assertEquals(.6f, PREVIEW_HEIGHT_FRACTION, .0001f)
        assertEquals((480f * .5f) / (640f * .6f), previewCropAspect(480, 640), .0001f)
        assertEquals((1280f * .5f) / (720f * .6f), previewCropAspect(1280, 720), .0001f)
    }
}
