package com.example.ffandroidapp.capture

import android.Manifest
import android.content.pm.PackageManager
import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Bundle
import android.view.Surface
import android.view.TextureView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.example.ffandroidapp.ui.theme.FFAndroidAppTheme
import com.example.ffandroidapp.measurement.MeasurementViewModel
import com.example.ffandroidapp.users.UserSelectionViewModel
import com.example.ffandroidapp.video.RecordingReservation
import com.example.ffandroidapp.video.StoredVideo
import com.example.ffandroidapp.video.VideoManager
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CaptureTestActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var capture: VideoCaptureController
    private lateinit var manager: VideoManager
    private lateinit var selection: UserSelectionViewModel
    private lateinit var measurement: MeasurementViewModel
    private var state: CaptureState by mutableStateOf(CaptureState.Idle)
    private var current: StoredVideo? by mutableStateOf(null)
    private var storageBusy by mutableStateOf(false)
    private var recoveryMessage by mutableStateOf<String?>(null)
    private var stopped = false
    private var pending: Pair<String, RecordingReservation>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = VideoManager.create(this)
        selection = ViewModelProvider(this)[UserSelectionViewModel::class.java]
        measurement = ViewModelProvider(this)[MeasurementViewModel::class.java]
        capture = VideoCaptureController(this, this, ::onCaptureState)
        setContent {
            val users = selection.state
            val selected = users.selected
            val currentState = state
            val measurementState = measurement.state
            val busy = storageBusy || measurementState.running || currentState is CaptureState.Preparing || currentState is CaptureState.Recording || currentState is CaptureState.Saving
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (granted) beginCapture() else state = CaptureState.Error("カメラの権限が許可されていません")
            }
            LaunchedEffect(selected?.userId) { loadLatest(selected?.userId) }
            LaunchedEffect(measurementState.notice) {
                measurementState.notice?.let {
                    Toast.makeText(this@CaptureTestActivity, it, Toast.LENGTH_LONG).show()
                    measurement.consumeNotice()
                }
            }
            FFAndroidAppTheme {
                Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("撮影テスト（前面カメラ・10秒・音声なし）")
                    recoveryMessage?.let { Text(it) }
                    Text(when {
                        users.loading -> "ユーザを取得中…"
                        users.error != null -> users.error
                        users.loaded && users.users.isEmpty() -> "ユーザはまだいません"
                        selected == null -> "ユーザを選択してください"
                        else -> "選択中: ${selected.name}"
                    })
                    users.users.forEach { user ->
                        Button(enabled = !busy && !users.loading, onClick = { selection.select(user.userId) }) {
                            Text(if (selected?.userId == user.userId) "選択中: ${user.name}" else user.name)
                        }
                    }
                    Button(enabled = !busy && !users.loading, onClick = selection::refresh) { Text("ユーザ一覧を更新") }
                    Text(when (currentState) {
                        CaptureState.Idle -> "撮影待ち"
                        CaptureState.Preparing -> "準備中"
                        CaptureState.Recording -> "撮影中"
                        CaptureState.Saving -> "保存中"
                        is CaptureState.Completed -> "保存完了"
                        is CaptureState.Error -> currentState.message
                    })
                    if (measurementState.running) Text("送信・分析中…")
                    Button(enabled = selected != null && !busy, onClick = {
                        if (ContextCompat.checkSelfPermission(this@CaptureTestActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) beginCapture()
                        else permission.launch(Manifest.permission.CAMERA)
                    }) { Text("撮影開始") }
                    current?.takeIf { it.userId == selected?.userId }?.let { video ->
                        Text("動画ID: ${video.id}")
                        Text("撮影日時: ${video.capturedAt}")
                        key(video.id) {
                            var showVideo by remember { mutableStateOf(false) }
                            BackHandler(enabled = showVideo) { showVideo = false }
                            Button(enabled = !busy, onClick = { showVideo = !showVideo }) {
                                Text(if (showVideo) "動画を閉じる" else "動画を再生")
                            }
                            if (showVideo) {
                                AndroidView(factory = { context ->
                                    FitVideoView(context, video.file.absolutePath) {
                                        state = CaptureState.Error("動画を再生できませんでした")
                                    }
                                }, modifier = Modifier.fillMaxWidth().height(240.dp))
                            }
                        }
                        Button(enabled = !busy, onClick = { deleteVideo(video) }) { Text("動画を削除") }
                    }
                }
            }
        }
        scope.launch {
            try {
                val report = withContext(Dispatchers.IO) { manager.recover() }
                if (report.interruptedRecordings.isNotEmpty() || report.missingVideos.isNotEmpty() || report.failedDeletions.isNotEmpty()) {
                    recoveryMessage = "未完了 ${report.interruptedRecordings.size}件・動画不明 ${report.missingVideos.size}件・削除失敗 ${report.failedDeletions.size}件"
                }
            } catch (_: Exception) { recoveryMessage = "動画管理情報を確認できませんでした" }
        }
    }

    private suspend fun loadLatest(userId: String?) {
        current = null
        if (userId == null) return
        storageBusy = true
        try {
            val latest = withContext(Dispatchers.IO) { manager.listReady(userId).firstOrNull() }
            if (selection.state.selected?.userId == userId) current = latest
        } catch (_: Exception) { state = CaptureState.Error("保存済み動画を取得できませんでした") }
        finally { storageBusy = false }
    }

    private fun beginCapture() {
        val user = selection.state.selected ?: return
        if (storageBusy || pending != null) return
        stopped = false
        state = CaptureState.Preparing
        scope.launch {
            try {
                val reservation = withContext(Dispatchers.IO) { manager.begin(user.userId, Instant.now()) }
                if (stopped) {
                    withContext(Dispatchers.IO) { manager.abandon(user.userId, reservation.id) }
                    state = CaptureState.Error("撮影を中断しました")
                } else {
                    pending = user.userId to reservation
                    capture.start(reservation.file)
                }
            } catch (_: Exception) {
                val session = pending
                pending = null
                if (session != null) {
                    try { withContext(Dispatchers.IO) { manager.abandon(session.first, session.second.id) } }
                    catch (_: Exception) { }
                }
                state = CaptureState.Error("撮影の準備に失敗しました")
            }
        }
    }

    private fun onCaptureState(next: CaptureState) {
        val session = pending
        when (next) {
            is CaptureState.Completed -> {
                if (session == null) return
                pending = null
                state = CaptureState.Saving
                scope.launch {
                    try {
                        val video = withContext(Dispatchers.IO) { manager.complete(session.first, session.second.id) }
                        if (selection.state.selected?.userId == video.userId) current = video
                        state = next
                        measurement.submit(video.userId, video.id)
                    } catch (_: Exception) { state = CaptureState.Error("動画情報の保存に失敗しました") }
                }
            }
            is CaptureState.Error -> {
                pending = null
                state = next
                if (session != null) scope.launch {
                    try { withContext(Dispatchers.IO) { manager.abandon(session.first, session.second.id) } }
                    catch (_: Exception) { state = CaptureState.Error("中断した動画の状態を記録できませんでした") }
                }
            }
            else -> state = next
        }
    }

    private fun deleteVideo(video: StoredVideo) {
        storageBusy = true
        scope.launch {
            try {
                val deleted = withContext(Dispatchers.IO) { manager.delete(video.userId, video.id) }
                if (!deleted) throw IllegalStateException("Video not found")
                current = null
                state = CaptureState.Idle
                loadLatest(video.userId)
            } catch (_: Exception) { state = CaptureState.Error("動画を削除できませんでした") }
            finally { storageBusy = false }
        }
    }

    override fun onStop() {
        super.onStop()
        stopped = true
        if (pending != null) capture.cancel()
    }
}

/** TextureView remains clipped by the Compose scroll container. */
private class FitVideoView(
    context: Context,
    private val path: String,
    private val onError: () -> Unit,
) : TextureView(context), TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var surface: Surface? = null
    private var videoWidth = 0
    private var videoHeight = 0

    init { surfaceTextureListener = this }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        val output = Surface(texture)
        surface = output
        try {
            val media = MediaPlayer()
            player = media
            media.apply {
                media.setDataSource(path)
                media.setSurface(output)
                media.setOnVideoSizeChangedListener { _, w, h -> this@FitVideoView.videoWidth = w; this@FitVideoView.videoHeight = h; fitVideo() }
                media.setOnPreparedListener { prepared ->
                    this@FitVideoView.videoWidth = prepared.videoWidth
                    this@FitVideoView.videoHeight = prepared.videoHeight
                    fitVideo()
                    prepared.start()
                }
                media.setOnErrorListener { _, _, _ -> releasePlayer(); onError(); true }
                media.prepareAsync()
            }
        } catch (_: Exception) {
            releasePlayer()
            onError()
        }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) { fitVideo() }
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean { releasePlayer(); return true }

    private fun fitVideo() {
        if (width <= 0 || height <= 0 || videoWidth <= 0 || videoHeight <= 0) return
        val containerRatio = width.toFloat() / height
        val videoRatio = videoWidth.toFloat() / videoHeight
        val scaleX = if (videoRatio < containerRatio) videoRatio / containerRatio else 1f
        val scaleY = if (videoRatio > containerRatio) containerRatio / videoRatio else 1f
        setTransform(Matrix().apply { setScale(scaleX, scaleY, width / 2f, height / 2f) })
    }

    private fun releasePlayer() {
        player?.release()
        player = null
        surface?.release()
        surface = null
    }
}
