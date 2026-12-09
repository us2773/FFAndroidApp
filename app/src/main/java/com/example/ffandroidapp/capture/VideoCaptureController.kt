package com.example.ffandroidapp.capture

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.io.File
import java.util.UUID

sealed interface CaptureState {
    data object Idle : CaptureState
    data object Preparing : CaptureState
    data object Recording : CaptureState
    data object Saving : CaptureState
    data class Completed(val file: File) : CaptureState
    data class Error(val message: String) : CaptureState
}

/** Records one silent video to private app storage. All calls are made on the main thread. */
class VideoCaptureController(
    context: Context,
    private val owner: LifecycleOwner,
    private val onState: (CaptureState) -> Unit,
) {
    private val context = context.applicationContext
    private val executor = ContextCompat.getMainExecutor(context)
    private val handler = Handler(Looper.getMainLooper())
    private var provider: ProcessCameraProvider? = null
    private var video: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var output: File? = null
    private var active = false
    private var cancelled = false
    private val stopRecording = Runnable {
        if (active && recording != null) {
            onState(CaptureState.Saving)
            recording?.stop()
        }
    }

    fun start() {
        if (active) return
        active = true
        cancelled = false
        onState(CaptureState.Preparing)
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (!active || cancelled) return@addListener
            try {
                val cameraProvider = future.get()
                provider = cameraProvider
                val capture = VideoCapture.withOutput(Recorder.Builder().build())
                video = capture
                cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, capture)
                val directory = File(context.filesDir, "videos")
                check(directory.isDirectory || directory.mkdirs()) { "保存先を作成できません" }
                val file = File(directory, "capture-${UUID.randomUUID()}.mp4")
                output = file
                recording = capture.output.prepareRecording(context, FileOutputOptions.Builder(file).build())
                    .start(executor) { event ->
                        when (event) {
                            is VideoRecordEvent.Start -> {
                                if (cancelled) return@start
                                onState(CaptureState.Recording)
                                handler.postDelayed(stopRecording, 10_000)
                            }
                            is VideoRecordEvent.Finalize -> {
                                handler.removeCallbacks(stopRecording)
                                val success = !cancelled && !event.hasError() && file.isFile && file.length() > 0
                                if (!success) file.delete()
                                release()
                                if (!cancelled) onState(if (success) CaptureState.Completed(file) else CaptureState.Error("撮影または保存に失敗しました"))
                            }
                        }
                    }
            } catch (_: Exception) {
                output?.delete()
                release()
                onState(CaptureState.Error("カメラを開始できませんでした"))
            }
        }, executor)
    }

    /** Cancel an interrupted recording; finalized partial files are removed. */
    fun cancel() {
        if (!active) return
        cancelled = true
        handler.removeCallbacks(stopRecording)
        val current = recording
        if (current != null) current.stop() else {
            output?.delete()
            release()
        }
    }

    private fun release() {
        video?.let { provider?.unbind(it) }
        video = null
        recording = null
        output = null
        active = false
    }
}
