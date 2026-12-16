package com.example.ffandroidapp.video

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.util.UUID
import java.io.File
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

    @Test fun managedVideoCanBeReadAfterDatabaseReopensAndDeleted() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val directory = File(context.filesDir, "video-test-${UUID.randomUUID()}")
        val user = "test-${UUID.randomUUID()}"
        val firstDb = VideoDatabase(context)
        val reservation = VideoManager(directory, firstDb).begin(user, Instant.parse("2026-12-10T00:00:00Z"))
        try {
            reservation.file.writeText("video")
            VideoManager(directory, firstDb).complete(user, reservation.id)
            firstDb.close()
            val nextDb = VideoDatabase(context)
            try {
                val manager = VideoManager(directory, nextDb)
                assertEquals(reservation.id, manager.listReady(user).single().id)
                assertEquals(Instant.parse("2026-12-10T00:00:00Z"), manager.get(user, reservation.id)?.capturedAt)
                assertTrue(manager.delete(user, reservation.id))
                assertFalse(reservation.file.exists())
                assertNull(nextDb.find(reservation.id))
            } finally { nextDb.close() }
        } finally {
            firstDb.close()
            directory.delete()
        }
    }
}
