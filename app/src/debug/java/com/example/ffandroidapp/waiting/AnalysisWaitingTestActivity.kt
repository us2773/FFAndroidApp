package com.example.ffandroidapp.waiting

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.ffandroidapp.ui.waiting.AnalysisWaitingScreen
import com.example.ffandroidapp.ui.waiting.DemoAnalysisMessage

class AnalysisWaitingTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AnalysisWaitingScreen(message = DemoAnalysisMessage) }
    }
}
