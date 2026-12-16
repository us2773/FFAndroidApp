package com.example.ffandroidapp.video

import java.time.Instant

enum class VideoStatus { RECORDING, READY, DELETING }

data class VideoRecord(
    val id: String,
    val userId: String,
    val fileName: String,
    val capturedAt: Instant,
    val status: VideoStatus,
)

/** Storage operations are synchronous and must run off the main thread. */
interface VideoRecordStore {
    fun insert(record: VideoRecord)
    fun find(id: String): VideoRecord?
    fun list(): List<VideoRecord>
    fun changeStatus(id: String, expected: VideoStatus, next: VideoStatus): Boolean
    fun remove(id: String, expected: VideoStatus): Boolean
}
