package com.example.ffandroidapp.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme
import java.io.File

class CaptureTestActivity : ComponentActivity() {
    private var state: CaptureState by mutableStateOf(CaptureState.Idle)
    private lateinit var capture: VideoCaptureController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        state = latestVideo()
        capture = VideoCaptureController(this, this) { state = it }
        setContent {
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) capture.start() else state = CaptureState.Error("カメラの権限が許可されていません")
            }
            val current = state
            val busy = current is CaptureState.Preparing || current is CaptureState.Recording || current is CaptureState.Saving
            FFAndroidAppTheme {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("撮影テスト（前面カメラ・10秒・音声なし）")
                    Text(when (current) {
                        CaptureState.Idle -> "撮影待ち"
                        CaptureState.Preparing -> "準備中"
                        CaptureState.Recording -> "撮影中"
                        CaptureState.Saving -> "保存中"
                        is CaptureState.Completed -> "保存完了: ${current.file.name}"
                        is CaptureState.Error -> current.message
                    })
                    Button(enabled = !busy && current !is CaptureState.Completed, onClick = {
                        if (ContextCompat.checkSelfPermission(this@CaptureTestActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) capture.start()
                        else permission.launch(Manifest.permission.CAMERA)
                    }) { Text("撮影開始") }
                    if (current is CaptureState.Completed) {
                        key(current.file.absolutePath) {
                            AndroidView(
                                factory = { context -> VideoView(context).apply {
                                    setMediaController(MediaController(context).also { it.setAnchorView(this) })
                                    setVideoPath(current.file.absolutePath)
                                } },
                                modifier = Modifier.fillMaxWidth().height(240.dp),
                            )
                        }
                        Button(onClick = {
                            state = if (current.file.delete()) latestVideo() else CaptureState.Error("動画を削除できませんでした。画面を開き直して再試行してください")
                        }) { Text("動画を削除") }
                    }
                }
            }
        }
    }

    private fun latestVideo(): CaptureState = File(filesDir, "videos").listFiles()
        ?.filter { it.isFile && it.extension == "mp4" }
        ?.maxByOrNull { it.lastModified() }
        ?.let { CaptureState.Completed(it) } ?: CaptureState.Idle

    override fun onStop() {
        super.onStop()
        if (state is CaptureState.Preparing || state is CaptureState.Recording || state is CaptureState.Saving) {
            capture.cancel()
            state = CaptureState.Error("撮影を中断しました")
        }
    }
}
