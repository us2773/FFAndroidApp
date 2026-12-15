package com.example.ffandroidapp.capture

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.view.PreviewView
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

internal fun rotatedPreviewAspect(width: Int, height: Int, rotation: Int): Float? {
    if (width <= 0 || height <= 0) return null
    return if (rotation == 90 || rotation == 270) height.toFloat() / width
    else width.toFloat() / height
}

/** Owns only the analysis use case; the recording controller owns its own camera use case. */
@androidx.camera.core.ExperimentalGetImage
internal class FaceGuideCamera(context: Context, private val owner: LifecycleOwner, private val vm: GuideViewModel) {
    private val appContext = context.applicationContext
    private val main = ContextCompat.getMainExecutor(appContext)
    private val executor = Executors.newSingleThreadExecutor()
    private val detector = FaceDetection.getClient(FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
        .setMinFaceSize(.05f)
        .build())
    @Volatile private var closed = false
    private var provider: ProcessCameraProvider? = null
    private var analysis: ImageAnalysis? = null
    private var preview: Preview? = null
    private var desiredView: PreviewView? = null
    var previewAspect by mutableStateOf<Float?>(null)
        private set
    var previewError by mutableStateOf<String?>(null)
        private set

    fun start() {
        vm.startMonitoring()
        val future = ProcessCameraProvider.getInstance(appContext)
        future.addListener({
            if (!closed) try {
                val cameraProvider = future.get()
                provider = cameraProvider
                val useCase = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                analysis = useCase
                useCase.setAnalyzer(executor) { proxy ->
                    val image = proxy.image
                    if (image == null || closed) proxy.close() else {
                        val rotation = proxy.imageInfo.rotationDegrees
                        val width = if (rotation == 90 || rotation == 270) proxy.height else proxy.width
                        val height = if (rotation == 90 || rotation == 270) proxy.width else proxy.height
                        try {
                            detector.process(InputImage.fromMediaImage(image, rotation))
                                .addOnSuccessListener(main) { if (!closed) vm.update(it, width, height) }
                                .addOnFailureListener(main) { if (!closed) vm.error("顔検出を開始できません") }
                                .addOnCompleteListener { proxy.close() }
                        } catch (e: Exception) {
                            proxy.close()
                            main.execute { if (!closed) vm.error("顔検出を開始できません") }
                        }
                    }
                }
                cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, useCase)
                bindPreviewIfNeeded()
            } catch (e: Exception) {
                if (!closed) vm.error("カメラを開始できません")
            }
        }, main)
    }

    fun setPreviewView(view: PreviewView?) {
        if (closed) return
        desiredView = view
        if (view == null) {
            preview?.let { provider?.unbind(it) }
            preview = null
            previewError = null
        } else {
            bindPreviewIfNeeded()
        }
    }

    private fun bindPreviewIfNeeded() {
        val cameraProvider = provider ?: return
        val view = desiredView ?: return
        val rotation = view.display?.rotation ?: return
        if (closed || preview != null) return
        val useCase = Preview.Builder().setTargetRotation(rotation).build()
            .also { it.setSurfaceProvider(view.surfaceProvider) }
        try {
            cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, useCase)
            preview = useCase
            previewError = null
            refreshPreview()
        } catch (e: Exception) {
            cameraProvider.unbind(useCase)
            previewError = "カメラ画面を表示できません"
        }
    }

    /** Recheck the attached display and the Preview use case, including after rotation. */
    fun refreshPreview() {
        if (closed || desiredView == null) return
        if (preview == null) {
            if (previewError == null) bindPreviewIfNeeded()
            return
        }
        val useCase = preview ?: return
        desiredView?.display?.rotation?.let { rotation ->
            if (useCase.targetRotation != rotation) useCase.targetRotation = rotation
        }
        useCase.resolutionInfo?.let { info ->
            previewAspect = rotatedPreviewAspect(info.cropRect.width(), info.cropRect.height(), info.rotationDegrees)
        }
    }

    fun close() {
        if (closed) return
        closed = true
        analysis?.clearAnalyzer()
        preview?.let { provider?.unbind(it) }
        preview = null
        analysis?.let { provider?.unbind(it) }
        analysis = null
        detector.close()
        executor.shutdown()
    }
}
