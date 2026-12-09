package com.example.ffandroidapp.video

import android.content.Context
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID

data class RecordingReservation(val id: String, val file: File)
data class StoredVideo(val id: String, val userId: String, val capturedAt: Instant, val file: File)
data class RecoveryReport(val interruptedRecordings: List<String>, val missingVideos: List<String>, val failedDeletions: List<String>)

/**
 * One entry point for managed video metadata and files. All calls are synchronous and
 * must run off the main thread. Recovery is limited to records owned by this manager;
 * existing unmanaged files are never discovered or deleted.
 */
class VideoManager(private val directory: File, private val store: VideoRecordStore) {
    companion object {
        private val lock = Any()
        private val active = mutableSetOf<String>()

        fun create(context: Context): VideoManager = VideoManager(
            File(context.applicationContext.filesDir, "managed-videos"), VideoDatabase(context),
        )
    }

    private fun activeKey(id: String) = "${directory.canonicalPath}:$id"

    /** Reserve metadata before recording, so a process interruption remains detectable. */
    fun begin(userId: String, capturedAt: Instant): RecordingReservation = synchronized(lock) {
        require(userId.isNotBlank()) { "User ID is required" }
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot create video directory")
        val id = UUID.randomUUID().toString()
        val record = VideoRecord(id, userId, "$id.mp4", capturedAt, VideoStatus.RECORDING)
        val file = fileFor(record)
        check(!file.exists()) { "Video destination already exists" }
        store.insert(record)
        active.add(activeKey(id))
        RecordingReservation(id, file)
    }

    /** Call only after the recorder confirms successful finalization. */
    fun complete(userId: String, id: String): StoredVideo = synchronized(lock) {
        val record = owned(userId, id) ?: throw IllegalArgumentException("Video not found")
        check(activeKey(id) in active && record.status == VideoStatus.RECORDING) { "Recording is not active" }
        try {
            val file = fileFor(record)
            if (!file.isFile || file.length() == 0L) throw IOException("Recorded video is missing or empty")
            check(store.changeStatus(id, VideoStatus.RECORDING, VideoStatus.READY)) { "Video state changed" }
            StoredVideo(id, record.userId, record.capturedAt, file)
        } finally {
            active.remove(activeKey(id))
        }
    }

    /** Mark a stopped or failed recording as inactive without deleting its data. */
    fun abandon(userId: String, id: String) = synchronized(lock) {
        val record = owned(userId, id) ?: throw IllegalArgumentException("Video not found")
        check(record.status == VideoStatus.RECORDING) { "Video is not recording" }
        active.remove(activeKey(id))
        Unit
    }

    fun get(userId: String, id: String): StoredVideo? = synchronized(lock) {
        val record = owned(userId, id) ?: return@synchronized null
        if (record.status != VideoStatus.READY) return@synchronized null
        val file = fileFor(record)
        if (!file.isFile || file.length() == 0L) throw IOException("Managed video is missing or empty")
        StoredVideo(record.id, record.userId, record.capturedAt, file)
    }

    /** List only completed videos belonging to the selected user. */
    fun listReady(userId: String): List<StoredVideo> = synchronized(lock) {
        require(userId.isNotBlank()) { "User ID is required" }
        store.list().filter { it.userId == userId && it.status == VideoStatus.READY }.map { record ->
            val file = fileFor(record)
            if (!file.isFile || file.length() == 0L) throw IOException("Managed video is missing or empty")
            StoredVideo(record.id, record.userId, record.capturedAt, file)
        }.sortedByDescending { it.capturedAt }
    }

    /** Deletion is resumable: persist intent before removing the file and metadata. */
    fun delete(userId: String, id: String): Boolean = synchronized(lock) {
        val record = owned(userId, id) ?: return@synchronized false
        check(activeKey(id) !in active) { "Cannot delete an active recording" }
        if (record.status != VideoStatus.DELETING) {
            check(store.changeStatus(id, record.status, VideoStatus.DELETING)) { "Video state changed" }
        }
        finishDeletion(record.copy(status = VideoStatus.DELETING))
        true
    }

    /** Report interrupted/missing videos and retry previously requested deletions. */
    fun recover(): RecoveryReport = synchronized(lock) {
        val interrupted = mutableListOf<String>()
        val missing = mutableListOf<String>()
        val failed = mutableListOf<String>()
        for (record in store.list()) {
            when (record.status) {
                VideoStatus.RECORDING -> if (activeKey(record.id) !in active) interrupted.add(record.id)
                VideoStatus.READY -> {
                    val file = fileFor(record)
                    if (!file.isFile || file.length() == 0L) missing.add(record.id)
                }
                VideoStatus.DELETING -> try { finishDeletion(record) } catch (_: IOException) { failed.add(record.id) }
            }
        }
        RecoveryReport(interrupted, missing, failed)
    }

    private fun owned(userId: String, id: String): VideoRecord? = store.find(id)?.takeIf { it.userId == userId }

    private fun fileFor(record: VideoRecord): File {
        require(record.fileName == "${record.id}.mp4" && runCatching { UUID.fromString(record.id) }.isSuccess) { "Invalid video path" }
        val file = File(directory, record.fileName).canonicalFile
        require(file.parentFile == directory.canonicalFile) { "Video path escapes storage directory" }
        return file
    }

    private fun finishDeletion(record: VideoRecord) {
        val file = fileFor(record)
        if (file.exists() && (!file.isFile || !file.delete())) throw IOException("Cannot delete video")
        check(store.remove(record.id, VideoStatus.DELETING)) { "Video state changed" }
    }
}
