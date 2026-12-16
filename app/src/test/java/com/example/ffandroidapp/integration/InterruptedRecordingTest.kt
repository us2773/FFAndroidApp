package com.example.ffandroidapp.integration

import com.example.ffandroidapp.ui.integration.discardInterruptedRecording
import com.example.ffandroidapp.video.VideoManager
import com.example.ffandroidapp.video.VideoRecord
import com.example.ffandroidapp.video.VideoRecordStore
import com.example.ffandroidapp.video.VideoStatus
import java.time.Instant
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class InterruptedRecordingTest {
    @get:Rule val temporary = TemporaryFolder()

    private class Store : VideoRecordStore {
        val rows = mutableMapOf<String, VideoRecord>()
        override fun insert(record: VideoRecord) { check(rows.putIfAbsent(record.id, record) == null) }
        override fun find(id: String) = rows[id]
        override fun list() = rows.values.toList()
        override fun changeStatus(id: String, expected: VideoStatus, next: VideoStatus): Boolean {
            val row = rows[id] ?: return false
            if (row.status != expected) return false
            rows[id] = row.copy(status = next)
            return true
        }
        override fun remove(id: String, expected: VideoStatus): Boolean {
            if (rows[id]?.status != expected) return false
            rows.remove(id)
            return true
        }
    }

    @Test fun `cancel removes only the interrupted video and record`() {
        val store = Store()
        val manager = VideoManager(temporary.newFolder(), store)
        val existing = manager.begin("u", Instant.EPOCH)
        existing.file.writeText("kept")
        manager.complete("u", existing.id)
        val current = manager.begin("u", Instant.EPOCH.plusSeconds(1))
        current.file.writeText("partial")

        discardInterruptedRecording(manager, "u", current.id)

        assertFalse(current.file.exists())
        assertNull(store.find(current.id))
        assertTrue(existing.file.exists())
        assertNotNull(manager.get("u", existing.id))
    }
}
