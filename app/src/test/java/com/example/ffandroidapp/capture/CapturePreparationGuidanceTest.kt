package com.example.ffandroidapp.capture

import com.example.ffandroidapp.ui.capture.guidanceText
import org.junit.Assert.assertEquals
import org.junit.Test

class CapturePreparationGuidanceTest {
    @Test fun guidanceUsesAgreedMessages() {
        val expected = mapOf(
            FaceGuidance.FACE_NOT_DETECTED to "顔が見える位置に来てね",
            FaceGuidance.MULTIPLE_FACES to "他の人が映ってるよ",
            FaceGuidance.MOVE_CLOSER to "もう少しカメラに近づいてみてね",
            FaceGuidance.MOVE_FARTHER_AWAY to "もう少しカメラから離れてみてね",
            FaceGuidance.FACE_OUT_OF_FRAME to "顔全体が映る位置に移動してね",
            FaceGuidance.FACE_FORWARD to "顔をまっすぐにしてね",
            FaceGuidance.STRAIGHTEN_HEAD to "首をまっすぐにしてね",
            FaceGuidance.READY to "いい感じ！撮影開始ボタンを押してね"
        )
        expected.forEach { (guidance, message) -> assertEquals(message, guidanceText(guidance)) }
    }
}
