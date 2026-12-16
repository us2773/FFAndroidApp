package com.example.ffandroidapp.sample

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.ffandroidapp.ui.sample.SampleApiScreen
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme

/** Retain the existing sample API screen after the main entry point becomes the integrated flow. */
class SampleApiTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FFAndroidAppTheme { SampleApiScreen() } }
    }
}
