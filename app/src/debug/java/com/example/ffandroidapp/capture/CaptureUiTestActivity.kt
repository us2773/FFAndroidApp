package com.example.ffandroidapp.capture

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ffandroidapp.ui.capture.CaptureScreen
import com.example.ffandroidapp.ui.capture.CaptureUiPhase
import kotlinx.coroutines.delay

private val demoMessages = listOf(
    "今回が初めての記録だね。このアプリは、表情筋の変化を数値的に調べて、疲れて見える特徴を可視化するよ。毎日記録すれば、疲れ顔の日の傾向が見えてくるかも。",
    "表情の記録を続けると、日々の変化を振り返ることができるよ。",
)

/** Simulated states for checking the UI without recording or sending data. */
class CaptureUiTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var phase by remember { mutableStateOf(CaptureUiPhase.Preparing) }
            var remaining by remember { mutableIntStateOf(10) }
            var elapsed by remember { mutableIntStateOf(0) }
            var messageIndex by remember { mutableIntStateOf(0) }
            LaunchedEffect(phase) {
                if (phase == CaptureUiPhase.Recording) {
                    while (remaining > 0) {
                        delay(1_000)
                        remaining--
                        elapsed++
                    }
                    phase = CaptureUiPhase.Analyzing
                }
            }
            LaunchedEffect(phase) {
                if (phase == CaptureUiPhase.Preparing || phase == CaptureUiPhase.Recording) messageIndex = 0
                if (phase == CaptureUiPhase.Analyzing) {
                    delay(1_000) // Allow the recording-to-analysis fade to finish.
                    while (true) {
                        delay(10_000)
                        messageIndex = (messageIndex + 1) % demoMessages.size
                        delay(1_000) // Display time excludes the fade-out and fade-in.
                    }
                }
            }
            Column {
                CaptureScreen(phase, remaining, elapsedSeconds = elapsed, userName = "サンプル", message = demoMessages[messageIndex],
                    onStart = { remaining = 10; elapsed = 0; phase = CaptureUiPhase.Recording },
                    onCancel = { phase = CaptureUiPhase.Preparing; remaining = 10; elapsed = 0 },
                    modifier = androidx.compose.ui.Modifier.weight(1f))
                if (phase == CaptureUiPhase.Preparing) {
                    OutlinedButton(onClick = { remaining = 30; elapsed = 0; phase = CaptureUiPhase.Recording }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                        Text("30秒の撮影を模擬")
                    }
                } else if (phase == CaptureUiPhase.Analyzing) {
                    OutlinedButton(onClick = { phase = CaptureUiPhase.Preparing; remaining = 10; elapsed = 0 }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                        Text("模擬確認を終了")
                    }
                }
            }
        }
    }
}
