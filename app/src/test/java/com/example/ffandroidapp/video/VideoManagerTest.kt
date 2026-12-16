package com.example.ffandroidapp.video

import java.io.File
import java.io.IOException
import java.time.Instant
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VideoManagerTest {
    @get:Rule val temporary = TemporaryFolder()
    private val time = Instant.parse("2026-12-10T00:00:00Z")

    private class Store : VideoRecordStore {
        val rows = linkedMapOf<String, VideoRecord>()
        var failRemove = false
        var failComplete = false
        override fun insert(record: VideoRecord) { check(rows.putIfAbsent(record.id, record) == null) }
        override fun find(id: String) = rows[id]
        override fun list() = rows.values.toList()
        override fun changeStatus(id: String, expected: VideoStatus, next: VideoStatus): Boolean {
            if (failComplete && next == VideoStatus.READY) throw IOException("DB failure")
            val row = rows[id] ?: return false
            if (row.status != expected) return false
            rows[id] = row.copy(status = next)
            return true
        }
        override fun remove(id: String, expected: VideoStatus): Boolean {
            if (failRemove) throw IOException("DB failure")
            val row = rows[id] ?: return false
            if (row.status != expected) return false
            rows.remove(id)
            return true
        }
    }

    @Test fun `recording completion persists owner time and private file`() {
        val store = Store()
        val directory = temporary.newFolder("videos")
        val manager = VideoManager(directory, store)
        val reservation = manager.begin("u1", time)
        assertNull(manager.get("u1", reservation.id))
        assertEquals(emptyList<String>(), manager.recover().interruptedRecordings)
        reservation.file.writeText("video")
        val result = manager.complete("u1", reservation.id)
        assertEquals(time, result.capturedAt)
        assertEquals("u1", result.userId)
        assertEquals(result, VideoManager(directory, store).get("u1", reservation.id))
        assertNull(manager.get("other", reservation.id))
        assertFalse(manager.delete("other", reservation.id))
        assertTrue(manager.delete("u1", reservation.id))
        assertFalse(reservation.file.exists())
        assertNull(store.find(reservation.id))
    }

    @Test fun `interrupted recording is reported and never deleted automatically`() {
        val store = Store()
        val directory = temporary.newFolder("videos")
        val manager = VideoManager(directory, store)
        val unmanaged = File(directory, "old.mp4").apply { writeText("old") }
        val reservation = manager.begin("u1", time)
        reservation.file.writeText("partial")
        manager.abandon("u1", reservation.id)
        assertEquals(listOf(reservation.id), VideoManager(directory, store).recover().interruptedRecordings)
        assertTrue(reservation.file.exists())
        assertTrue(unmanaged.exists())
        assertTrue(manager.delete("u1", reservation.id))
        assertTrue(unmanaged.exists())
    }

    @Test fun `failed completion preserves data and reports interrupted record`() {
        val store = Store()
        val manager = VideoManager(temporary.newFolder("videos"), store)
        val reservation = manager.begin("u1", time)
        reservation.file.writeText("video")
        store.failComplete = true
        try { manager.complete("u1", reservation.id); fail("Expected failure") } catch (_: IOException) { }
        assertTrue(reservation.file.exists())
        assertEquals(listOf(reservation.id), manager.recover().interruptedRecordings)
    }

    @Test fun `failed database deletion is retried after file removal`() {
        val store = Store()
        val manager = VideoManager(temporary.newFolder("videos"), store)
        val reservation = manager.begin("u1", time)
        reservation.file.writeText("video")
        manager.complete("u1", reservation.id)
        store.failRemove = true
        try { manager.delete("u1", reservation.id); fail("Expected failure") } catch (_: IOException) { }
        assertFalse(reservation.file.exists())
        assertEquals(VideoStatus.DELETING, store.find(reservation.id)?.status)
        assertEquals(listOf(reservation.id), manager.recover().failedDeletions)
        store.failRemove = false
        assertTrue(manager.recover().failedDeletions.isEmpty())
        assertNull(store.find(reservation.id))
    }

    @Test fun `missing managed video is reported and active recording cannot be deleted`() {
        val store = Store()
        val manager = VideoManager(temporary.newFolder("videos"), store)
        val reservation = manager.begin("u1", time)
        try { manager.delete("u1", reservation.id); fail("Expected failure") } catch (_: IllegalStateException) { }
        reservation.file.writeText("video")
        manager.complete("u1", reservation.id)
        reservation.file.delete()
        assertEquals(listOf(reservation.id), manager.recover().missingVideos)
        try { manager.get("u1", reservation.id); fail("Expected failure") } catch (_: IOException) { }
    }

    @Test fun `list returns only completed videos of requested user in time order`() {
        val store = Store()
        val manager = VideoManager(temporary.newFolder("videos"), store)
        val early = manager.begin("u1", time)
        early.file.writeText("video")
        manager.complete("u1", early.id)
        val later = manager.begin("u1", time.plusSeconds(30))
        later.file.writeText("video")
        manager.complete("u1", later.id)
        val other = manager.begin("u2", time)
        other.file.writeText("video")
        manager.complete("u2", other.id)
        val pending = manager.begin("u1", time)
        assertEquals(listOf(later.id, early.id), manager.listReady("u1").map { it.id })
        assertEquals(listOf(other.id), manager.listReady("u2").map { it.id })
        manager.abandon("u1", pending.id)
    }
}
