package com.fatitube.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Database lokal FatiTube: antrean unduhan dan riwayat browser. */
class LocalDatabase(context: Context) : SQLiteOpenHelper(context, "fatitube.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE downloads (
            id TEXT PRIMARY KEY NOT NULL, url TEXT NOT NULL, name TEXT NOT NULL,
            agent TEXT NOT NULL, status TEXT NOT NULL, bytes INTEGER NOT NULL,
            total INTEGER NOT NULL, etag TEXT NOT NULL)""")
        db.execSQL("""CREATE TABLE browser_history (
            id INTEGER PRIMARY KEY AUTOINCREMENT, url TEXT NOT NULL,
            title TEXT NOT NULL DEFAULT '', visited_at INTEGER NOT NULL)""")
        db.execSQL("CREATE INDEX history_visited_idx ON browser_history(visited_at DESC)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    @Synchronized fun readDownloads(): List<Item> {
        val result = mutableListOf<Item>()
        readableDatabase.query("downloads", null, null, null, null, null, "rowid DESC").use { c ->
            while (c.moveToNext()) result += Item(
                c.getString(c.getColumnIndexOrThrow("id")), c.getString(c.getColumnIndexOrThrow("url")),
                c.getString(c.getColumnIndexOrThrow("name")), c.getString(c.getColumnIndexOrThrow("agent")),
                runCatching { Status.valueOf(c.getString(c.getColumnIndexOrThrow("status"))) }.getOrDefault(Status.FAILED),
                c.getLong(c.getColumnIndexOrThrow("bytes")), c.getLong(c.getColumnIndexOrThrow("total")),
                c.getString(c.getColumnIndexOrThrow("etag")))
        }
        return result
    }

    @Synchronized fun writeDownloads(items: List<Item>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("downloads", null, null)
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("id", item.id); put("url", item.url); put("name", item.name); put("agent", item.agent)
                    put("status", item.status.name); put("bytes", item.bytes); put("total", item.total); put("etag", item.etag)
                }
                db.insertOrThrow("downloads", null, values)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    @Synchronized fun addVisit(url: String, title: String = "") {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        val values = ContentValues().apply {
            put("url", url); put("title", title); put("visited_at", System.currentTimeMillis())
        }
        writableDatabase.insert("browser_history", null, values)
        writableDatabase.execSQL("DELETE FROM browser_history WHERE id NOT IN (SELECT id FROM browser_history ORDER BY visited_at DESC LIMIT 300)")
    }

    @Synchronized fun history(limit: Int = 100): List<Visit> {
        val result = mutableListOf<Visit>()
        readableDatabase.query("browser_history", arrayOf("url", "title", "visited_at"), null, null,
            null, null, "visited_at DESC", limit.toString()).use { c ->
            while (c.moveToNext()) result += Visit(c.getString(0), c.getString(1), c.getLong(2))
        }
        return result
    }

    @Synchronized fun clearHistory() { writableDatabase.delete("browser_history", null, null) }
}

data class Visit(val url: String, val title: String, val visitedAt: Long)

object BrowserHistory {
    @Volatile private var database: LocalDatabase? = null
    private fun db(context: Context) = database ?: synchronized(this) {
        database ?: LocalDatabase(context.applicationContext).also { database = it }
    }
    fun add(context: Context, url: String, title: String = "") = db(context).addVisit(url, title)
    fun list(context: Context) = db(context).history()
    fun clear(context: Context) = db(context).clearHistory()
}
