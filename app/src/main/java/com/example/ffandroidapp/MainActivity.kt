package com.example.ffandroidapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.ffandroidapp.ui.sample.SampleApiScreen
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FFAndroidAppTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { padding ->
                    SampleApiScreen(modifier = Modifier.padding(padding))
                }
            }
        }
    }
}
