package com.example.ffandroidapp.ui.integration

import com.example.ffandroidapp.video.VideoManager

/** The user cancelled this recording; discard only its own temporary video and record. */
internal fun discardInterruptedRecording(manager: VideoManager, userId: String, videoId: String) {
    manager.abandon(userId, videoId)
    check(manager.delete(userId, videoId)) { "Interrupted video could not be deleted" }
}
