package com.example.ffandroidapp.video

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant

/** The database contains metadata only; video bytes remain in private app storage. */
class VideoDatabase(context: Context) : SQLiteOpenHelper(context.applicationContext, "videos.db", null, 1), VideoRecordStore {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE videos (
            id TEXT PRIMARY KEY NOT NULL,
            user_id TEXT NOT NULL CHECK (length(trim(user_id)) > 0),
            file_name TEXT UNIQUE NOT NULL,
            captured_at TEXT NOT NULL,
            status TEXT NOT NULL CHECK (status IN ('RECORDING', 'READY', 'DELETING'))
        )""")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        throw IllegalStateException("Unsupported video database upgrade: $oldVersion to $newVersion")
    }

    override fun insert(record: VideoRecord) {
        writableDatabase.insertOrThrow("videos", null, ContentValues().apply {
            put("id", record.id); put("user_id", record.userId); put("file_name", record.fileName)
            put("captured_at", record.capturedAt.toString()); put("status", record.status.name)
        })
    }

    override fun find(id: String): VideoRecord? = readableDatabase.query(
        "videos", null, "id = ?", arrayOf(id), null, null, null,
    ).use { if (it.moveToFirst()) it.record() else null }

    override fun list(): List<VideoRecord> = readableDatabase.query(
        "videos", null, null, null, null, null, "captured_at DESC",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.record()) } }

    override fun changeStatus(id: String, expected: VideoStatus, next: VideoStatus): Boolean =
        writableDatabase.update("videos", ContentValues().apply { put("status", next.name) },
            "id = ? AND status = ?", arrayOf(id, expected.name)) == 1

    override fun remove(id: String, expected: VideoStatus): Boolean =
        writableDatabase.delete("videos", "id = ? AND status = ?", arrayOf(id, expected.name)) == 1

    private fun Cursor.record(): VideoRecord = VideoRecord(
        id = getString(getColumnIndexOrThrow("id")),
        userId = getString(getColumnIndexOrThrow("user_id")),
        fileName = getString(getColumnIndexOrThrow("file_name")),
        capturedAt = Instant.parse(getString(getColumnIndexOrThrow("captured_at"))),
        status = VideoStatus.valueOf(getString(getColumnIndexOrThrow("status"))),
    )
}
