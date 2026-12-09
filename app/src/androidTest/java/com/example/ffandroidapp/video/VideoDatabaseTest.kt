package com.example.ffandroidapp.video

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VideoDatabaseTest {
    @Test fun metadataSurvivesReopeningAndSupportsConditionalUpdates() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val id = UUID.randomUUID().toString()
        val record = VideoRecord(id, "test-user", "$id.mp4", Instant.parse("2026-12-10T00:00:00Z"), VideoStatus.RECORDING)
        var db = VideoDatabase(context)
        try {
            db.insert(record)
            db.close()
            db = VideoDatabase(context)
            assertEquals(record, db.find(id))
            assertFalse(db.changeStatus(id, VideoStatus.READY, VideoStatus.DELETING))
            assertTrue(db.changeStatus(id, VideoStatus.RECORDING, VideoStatus.READY))
            assertEquals(VideoStatus.READY, db.find(id)?.status)
            assertTrue(db.remove(id, VideoStatus.READY))
            assertNull(db.find(id))
        } finally {
            db.find(id)?.let { db.remove(id, it.status) }
            db.close()
        }
    }
}
