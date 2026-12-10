package com.example.ffandroidapp.capture

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ffandroidapp.ui.capture.CaptureScreen
import kotlinx.coroutines.delay

/** Simulated states for checking the UI without recording or sending data. */
class CaptureUiTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var recording by remember { mutableStateOf(false) }
            var remaining by remember { mutableIntStateOf(10) }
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
            CaptureScreen(recording, remaining, message = null, onStart = { recording = true })
        }
    }
}
