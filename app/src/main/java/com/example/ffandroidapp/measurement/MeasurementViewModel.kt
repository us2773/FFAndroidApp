package com.example.ffandroidapp.measurement

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ffandroidapp.api.MeasurementApi
import com.example.ffandroidapp.api.MeasurementResult
import com.example.ffandroidapp.video.VideoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MeasurementState(
    val running: Boolean = false,
    val videoId: String? = null,
    val result: MeasurementResult? = null,
    val notice: String? = null,
)

/** Holds the most recent response for the screen lifetime, including across rotation. */
class MeasurementViewModel(application: Application) : AndroidViewModel(application) {
    private val manager = VideoManager.create(application)
    private val api = MeasurementApi()
    var state by mutableStateOf(MeasurementState())
        private set

    fun submit(userId: String, videoId: String) {
        if (state.running) return
        state = MeasurementState(running = true, videoId = videoId)
        viewModelScope.launch {
            val result = try {
                val video = withContext(Dispatchers.IO) { manager.get(userId, videoId) }
                if (video == null) MeasurementResult.InvalidInput else api.analyze(video.file, video.userId, video.capturedAt)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                MeasurementResult.InvalidInput
            }
            state = MeasurementState(videoId = videoId, result = result, notice = message(result))
        }
    }

    fun consumeNotice() { state = state.copy(notice = null) }

    private fun message(result: MeasurementResult): String = when (result) {
        is MeasurementResult.Response -> "HTTP ${result.httpStatus} / status: ${result.body.status}"
        is MeasurementResult.HttpFailure -> "HTTP ${result.httpStatus}" + (result.analysisStatus?.let { " / status: $it" } ?: "")
        is MeasurementResult.InvalidResponse -> "HTTP ${result.httpStatus} / 応答を読み取れませんでした"
        is MeasurementResult.NetworkFailure -> "通信に失敗しました。結果の保存状況を確認してください"
        MeasurementResult.InvalidInput -> "動画または接続設定を確認してください"
    }
}
