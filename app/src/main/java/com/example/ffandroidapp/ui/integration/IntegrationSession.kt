package com.example.ffandroidapp.ui.integration

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.ffandroidapp.api.UserIdentity
import com.example.ffandroidapp.ui.result.ResultPage
import com.example.ffandroidapp.video.RecordingReservation

/** State survives activity recreation; the camera remains bound to the current activity. */
class IntegrationSession : ViewModel() {
    var stage by mutableStateOf(IntegrationStage.Selecting)
    var selected by mutableStateOf<UserIdentity?>(null)
    var pages by mutableStateOf<List<ResultPage>>(emptyList())
    var elapsedSeconds by mutableIntStateOf(0)
    internal var pending: Pair<String, RecordingReservation>? = null
    internal var stopRequested = false
    internal var expectedCancel = false
    internal var awaitingMeasurement = false
    internal var recordingStartedAt = 0L
}
