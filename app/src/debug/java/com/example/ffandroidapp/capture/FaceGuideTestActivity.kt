package com.example.ffandroidapp.capture

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceContour
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.delay

class FaceGuideTestActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: GuideViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
            var granted by remember {
                mutableStateOf(ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            }
            val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                granted = it
                if (!it) vm.error("カメラの権限が必要です")
            }
            LaunchedEffect(Unit) { if (!granted) request.launch(Manifest.permission.CAMERA) }
            Row(Modifier.fillMaxSize().background(Color.White)) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    if (granted) FaceCamera(vm, Modifier.fillMaxSize())
                    else Button(onClick = { request.launch(Manifest.permission.CAMERA) }) { Text("カメラを許可") }
                }
                val state = vm.state
                LazyColumn(Modifier.weight(1f).fillMaxHeight().padding(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    item { FaceGuideIcon(vm.uiState, Modifier.fillMaxWidth().height(180.dp)) }
                    item { Text(state.message, fontSize = 14.sp, color = Color.Black) }
                    items(state.rows.ifEmpty { unknownRows() }) { row ->
                        Column {
                            Row {
                                Text("${row.name}：", fontSize = 20.sp, color = Color.Black)
                                Text(row.result.name, fontSize = 20.sp, color = when (row.result) {
                                    Verdict.OK -> Color(0xFF008000)
                                    Verdict.NG -> Color.Red
                                    Verdict.UNKNOWN -> Color.Black
                                })
                            }
                            Text(row.condition, fontSize = 13.sp, color = Color.DarkGray)
                        }
                    }
                }
            }
        }
    }
}

@androidx.camera.core.ExperimentalGetImage
@Composable
private fun FaceCamera(vm: GuideViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FIT_CENTER } }
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember {
        FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
            .setMinFaceSize(0.05f)
            .build())
    }
    LaunchedEffect(vm) {
        vm.startMonitoring()
        while (true) {
            delay(200)
            vm.checkForStaleResult(SystemClock.elapsedRealtime())
        }
    }
    DisposableEffect(owner) {
        var disposed = false
        var provider: ProcessCameraProvider? = null
        val future = ProcessCameraProvider.getInstance(context)
        val main = ContextCompat.getMainExecutor(context)
        future.addListener({
            if (!disposed) {
                try {
                    provider = future.get()
                    val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                    val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
                    analysis.setAnalyzer(executor) { proxy ->
                        val media = proxy.image
                        if (media == null) proxy.close() else {
                            val rotation = proxy.imageInfo.rotationDegrees
                            val width = if (rotation == 90 || rotation == 270) proxy.height else proxy.width
                            val height = if (rotation == 90 || rotation == 270) proxy.width else proxy.height
                            try {
                                detector.process(InputImage.fromMediaImage(media, rotation))
                                    .addOnSuccessListener(main) { if (!disposed) vm.update(it, width, height) }
                                    .addOnFailureListener(main) { if (!disposed) vm.error("顔検出エラー: ${it.localizedMessage}") }
                                    .addOnCompleteListener { proxy.close() }
                            } catch (e: Exception) {
                                proxy.close()
                                main.execute { if (!disposed) vm.error("顔検出エラー: ${e.localizedMessage}") }
                            }
                        }
                    }
                    provider?.bindToLifecycle(owner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
                } catch (e: Exception) {
                    vm.error("カメラを開始できません: ${e.localizedMessage}")
                }
            }
        }, main)
        onDispose {
            disposed = true
            provider?.unbindAll()
            detector.close()
            executor.shutdown()
        }
    }
    Box(modifier.background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        val state = vm.state
        Canvas(Modifier.fillMaxSize()) {
            val scale = min(size.width / state.width, size.height / state.height)
            val left = (size.width - state.width * scale) / 2f
            val top = (size.height - state.height * scale) / 2f
            state.markers.forEach { point ->
                drawCircle(Color.Yellow, radius = 3.dp.toPx(),
                    center = Offset(left + (state.width - point.x) * scale, top + point.y * scale))
            }
        }
    }
}
