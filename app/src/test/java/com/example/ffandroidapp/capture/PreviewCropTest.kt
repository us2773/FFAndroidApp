package com.example.ffandroidapp.capture

import com.example.ffandroidapp.ui.capture.PREVIEW_HEIGHT_FRACTION
import com.example.ffandroidapp.ui.capture.PREVIEW_WIDTH_FRACTION
import com.example.ffandroidapp.ui.capture.previewCropAspect
import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewCropTest {
    @Test fun cropUsesSixtyPercentWidthAndSeventyPercentHeight() {
        assertEquals(.6f, PREVIEW_WIDTH_FRACTION, .0001f)
        assertEquals(.7f, PREVIEW_HEIGHT_FRACTION, .0001f)
        assertEquals((480f * .6f) / (640f * .7f), previewCropAspect(480f / 640f), .0001f)
        assertEquals((1280f * .6f) / (720f * .7f), previewCropAspect(1280f / 720f), .0001f)
    }

    @Test fun previewAspectAccountsForCameraRotation() {
        assertEquals(480f / 640f, rotatedPreviewAspect(640, 480, 90)!!, .0001f)
        assertEquals(640f / 480f, rotatedPreviewAspect(640, 480, 0)!!, .0001f)
        assertEquals(480f / 640f, rotatedPreviewAspect(640, 480, 270)!!, .0001f)
        assertEquals(null, rotatedPreviewAspect(0, 480, 90))
    }
}
