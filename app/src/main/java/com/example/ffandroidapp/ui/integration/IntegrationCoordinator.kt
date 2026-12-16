package com.example.ffandroidapp.ui.integration

import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.viewModelScope
import com.example.ffandroidapp.api.ApiClient
import com.example.ffandroidapp.api.ApiResult
import com.example.ffandroidapp.api.MeasurementResult
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.capture.CaptureState
import com.example.ffandroidapp.capture.VideoCaptureController
import com.example.ffandroidapp.measurement.MeasurementViewModel
import com.example.ffandroidapp.ui.result.ResultPage
import com.example.ffandroidapp.users.UserSelectionViewModel
import com.example.ffandroidapp.video.RecordingReservation
import com.example.ffandroidapp.video.VideoManager
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class IntegrationStage { Home, Selecting, ConfirmingUser, Preparing, Starting, Recording, Saving, Analyzing, Results }

class IntegrationCoordinator(
    private val activity: ComponentActivity,
    val users: UserSelectionViewModel,
    val measurement: MeasurementViewModel,
    private val session: IntegrationSession,
) {
    private val manager = VideoManager.create(activity)
    private val capture = VideoCaptureController(activity, activity, ::onCaptureState)
    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pending: Pair<String, RecordingReservation>?
        get() = session.pending
        set(value) { session.pending = value }
    private var stopRequested: Boolean
        get() = session.stopRequested
        set(value) { session.stopRequested = value }
    private var expectedCancel: Boolean
        get() = session.expectedCancel
        set(value) { session.expectedCancel = value }
    private var awaitingMeasurement: Boolean
        get() = session.awaitingMeasurement
        set(value) { session.awaitingMeasurement = value }
    private var recordingStartedAt: Long
        get() = session.recordingStartedAt
        set(value) { session.recordingStartedAt = value }
    var stage: IntegrationStage
        get() = session.stage
        private set(value) { session.stage = value }
    var selected: UserIdentity?
        get() = session.selected
        private set(value) { session.selected = value }
    var pages: List<ResultPage>
        get() = session.pages
        private set(value) { session.pages = value }
    var elapsedSeconds: Int
        get() = session.elapsedSeconds
        private set(value) { session.elapsedSeconds = value }

    init {
        session.viewModelScope.launch {
            try {
                val report = withContext(Dispatchers.IO) { manager.recover() }
                if (report.interruptedRecordings.isNotEmpty() || report.missingVideos.isNotEmpty() || report.failedDeletions.isNotEmpty()) {
                    notifyError("動画管理", "未完了・動画不明・削除失敗の記録があります")
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { notifyError("動画管理", e.javaClass.simpleName) }
        }
    }

    fun openUserSelection() { stage = IntegrationStage.Selecting }

    fun returnHome() { stage = IntegrationStage.Home }

    fun navigateBack() { backDestination(stage)?.let { stage = it } }

    fun selectUser() {
        val user = users.state.selected
        if (user == null) { notifyError("ユーザ選択", "ユーザが選択されていません"); return }
        selected = user
        stage = IntegrationStage.ConfirmingUser
    }

    fun registeredUser(user: UserIdentity) {
        selected = user
        stage = IntegrationStage.ConfirmingUser
        users.refresh()
    }

    fun confirmUser() {
        if (selected == null) { notifyError("ユーザ確認", "ユーザが選択されていません"); return }
        stage = IntegrationStage.Preparing
    }

    fun selectionError(message: String) = notifyError("ユーザ取得", message)
    fun permissionDenied() = notifyError("カメラ権限", "カメラを使用できません")

    fun startCapture() {
        if (stage != IntegrationStage.Preparing) return
        val user = selected ?: run { notifyError("撮影準備", "ユーザが選択されていません"); return }
        stage = IntegrationStage.Starting
        elapsedSeconds = 0
        stopRequested = false
        expectedCancel = false
        session.viewModelScope.launch {
            var reservation: RecordingReservation? = null
            try {
                val created = withContext(Dispatchers.IO) {
                    manager.begin(user.userId, Instant.now()).also { reservation = it }
                }
                pending = user.userId to created
                if (stopRequested) {
                    pending = null
                    withContext(NonCancellable + Dispatchers.IO) { discardInterruptedRecording(manager, user.userId, created.id) }
                    stage = IntegrationStage.Preparing
                } else {
                    capture.start(created.file)
                }
            } catch (e: CancellationException) {
                reservation?.let { reserved ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        runCatching {
                            if (stopRequested) discardInterruptedRecording(manager, user.userId, reserved.id)
                            else manager.abandon(user.userId, reserved.id)
                        }.onFailure { Log.e("UIIntegration", "撮影予約の中断: ${it.javaClass.simpleName}") }
                    }
                    pending = null
                }
                throw e
            } catch (e: Exception) {
                reservation?.let { reserved ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        runCatching {
                            if (stopRequested) discardInterruptedRecording(manager, user.userId, reserved.id)
                            else manager.abandon(user.userId, reserved.id)
                        }.onFailure { Log.e("UIIntegration", "撮影予約の中断: ${it.javaClass.simpleName}") }
                    }
                    pending = null
                }
                stage = IntegrationStage.Preparing
                notifyError("撮影準備", e.javaClass.simpleName)
            }
        }
    }

    fun cancelCapture() {
        if (stage != IntegrationStage.Starting && stage != IntegrationStage.Recording) return
        expectedCancel = true
        stopRequested = true
        if (pending != null) capture.cancel()
    }

    fun onStop() { cancelCapture() }

    private fun onCaptureState(next: CaptureState) {
        when (next) {
            CaptureState.Idle, CaptureState.Preparing -> Unit
            CaptureState.Recording -> {
                stage = IntegrationStage.Recording
                recordingStartedAt = SystemClock.elapsedRealtime()
                session.viewModelScope.launch {
                    while (stage == IntegrationStage.Recording) {
                        elapsedSeconds = ((SystemClock.elapsedRealtime() - recordingStartedAt) / 1000).toInt().coerceIn(0, 10)
                        delay(200)
                    }
                }
            }
            CaptureState.Saving -> stage = IntegrationStage.Saving
            is CaptureState.Completed -> {
                val captureSession = pending ?: run { notifyError("撮影保存", "撮影情報がありません"); stage = IntegrationStage.Preparing; return }
                pending = null
                stage = IntegrationStage.Saving
                session.viewModelScope.launch {
                    try {
                        val video = withContext(Dispatchers.IO) { manager.complete(captureSession.first, captureSession.second.id) }
                        stage = IntegrationStage.Analyzing
                        awaitingMeasurement = true
                        measurement.submit(video.userId, video.id)
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { stage = IntegrationStage.Preparing; notifyError("動画保存", e.javaClass.simpleName) }
                }
            }
            is CaptureState.Error -> {
                val session = pending
                pending = null
                stage = IntegrationStage.Preparing
                val cancelled = expectedCancel
                if (!cancelled) notifyError("撮影", next.message)
                expectedCancel = false
                if (session != null) cleanupScope.launch {
                    try { withContext(NonCancellable + Dispatchers.IO) {
                        if (cancelled) discardInterruptedRecording(manager, session.first, session.second.id)
                        else manager.abandon(session.first, session.second.id)
                    } }
                    catch (e: Exception) { notifyError("撮影中断の記録", e.javaClass.simpleName) }
                }
            }
        }
    }

    fun onMeasurementResult(result: MeasurementResult?) {
        if (!awaitingMeasurement || result == null) return
        awaitingMeasurement = false
        when (result) {
            is MeasurementResult.Response -> {
                val body = result.body
                val reference = body.measurement
                if (body.status != "succeeded" || reference == null || body.result == null) {
                    stage = IntegrationStage.Preparing
                    notifyError("測定", "status=${body.status}, code=${body.error?.code ?: "none"}")
                    return
                }
                if (reference.userId != selected?.userId) {
                    stage = IntegrationStage.Preparing
                    notifyError("測定結果", "選択ユーザと結果が一致しません")
                    return
                }
                session.viewModelScope.launch {
                    try {
                        when (val response = loadResultPages(ApiClient(), body)) {
                            is ApiResult.Success -> {
                                val mapped = response.value
                                mapped.failedComparisons.forEach { notifyError("比較結果", "$it の比較に失敗しました") }
                                pages = mapped.pages
                                stage = IntegrationStage.Results
                            }
                            is ApiResult.HttpError -> failComparison("HTTP ${response.statusCode}")
                            is ApiResult.NetworkError -> failComparison(response.cause.javaClass.simpleName)
                            is ApiResult.InvalidResponse -> failComparison("応答を読み取れませんでした")
                        }
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { failComparison(e.javaClass.simpleName) }
                }
            }
            is MeasurementResult.HttpFailure -> failMeasurement("HTTP ${result.httpStatus}, status=${result.analysisStatus ?: "unknown"}")
            is MeasurementResult.InvalidResponse -> failMeasurement("HTTP ${result.httpStatus}: 応答を読み取れませんでした")
            is MeasurementResult.NetworkFailure -> failMeasurement(result.cause.javaClass.simpleName)
            MeasurementResult.InvalidInput -> failMeasurement("動画または接続設定を確認できません")
        }
    }

    private fun failMeasurement(detail: String) { stage = IntegrationStage.Preparing; notifyError("測定送信", detail) }
    private fun failComparison(detail: String) { stage = IntegrationStage.Preparing; notifyError("比較取得", detail) }

    fun returnToSelection() {
        pages = emptyList()
        selected = null
        stage = IntegrationStage.Selecting
    }

    fun returnFromResultsToHome() {
        pages = emptyList()
        selected = null
        stage = IntegrationStage.Home
    }

    fun notifyError(operation: String, detail: String) {
        Log.e("UIIntegration", "$operation: $detail")
        Toast.makeText(activity.applicationContext, "$operation で問題が発生しました。Logcatを確認してください", Toast.LENGTH_LONG).show()
    }
}
