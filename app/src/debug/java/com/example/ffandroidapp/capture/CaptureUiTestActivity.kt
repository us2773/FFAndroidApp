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
import kotlinx.coroutines.delay

private val demoMessages = listOf(
    "撮影が終わるまで、そのままでいてね。" to 5_000L,
    "今回が初めての記録だね。このアプリは、表情筋の変化を数値的に調べて、疲れて見える特徴を可視化するよ。毎日記録すれば、疲れ顔の日の傾向が見えてくるかも。" to 15_000L,
)

/** Simulated states for checking the UI without recording or sending data. */
class CaptureUiTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var recording by remember { mutableStateOf(false) }
            var remaining by remember { mutableIntStateOf(10) }
            var messageIndex by remember { mutableIntStateOf(0) }
            LaunchedEffect(recording) {
                if (recording) {
                    while (remaining > 0) {
                        delay(1_000)
                        remaining--
                    }
                    recording = false
                    remaining = 10
                }
            }
            LaunchedEffect(recording) {
                messageIndex = 0
                while (recording) {
                    delay(demoMessages[messageIndex].second)
                    messageIndex = (messageIndex + 1) % demoMessages.size
                }
            }
            Column {
                CaptureScreen(recording, remaining, message = demoMessages[messageIndex].first,
                    onStart = { remaining = 10; recording = true },
                    onCancel = { recording = false; remaining = 10 },
                    modifier = androidx.compose.ui.Modifier.weight(1f))
                if (!recording) {
                    OutlinedButton(onClick = { remaining = 30; recording = true }, modifier = androidx.compose.ui.Modifier.fillMaxWidth()) {
                        Text("文章のループを確認（30秒・模擬）")
                    }
                }
            }
        }
    }
}
