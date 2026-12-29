package com.fatitube.app

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class Video(
    val id: String, val title: String, val channel: String,
    val duration: String, val views: String, val thumb: String
)

/** YouTube Data API resmi: hanya mencari dan menampilkan. Kunci milik pengguna, disimpan di HP. */
object YouTube {
    // Hasil disimpan sementara agar kembali dari video tidak memakai kuota lagi.
    private val cache = java.util.concurrent.ConcurrentHashMap<String, List<Video>>()

    private fun prefs(c: Context) = c.getSharedPreferences("youtube", Context.MODE_PRIVATE)
    fun key(c: Context) = prefs(c).getString("key", "").orEmpty()
    fun saveKey(c: Context, key: String) = prefs(c).edit().putString("key", key.trim()).apply()

    private fun get(url: String, key: String): JSONObject {
        val http = URL(url).openConnection() as HttpURLConnection
        try {
            http.connectTimeout = 15_000
            http.readTimeout = 20_000
            http.setRequestProperty("X-Goog-Api-Key", key)
            if (http.responseCode != 200) throw IOException(
                if (http.responseCode in listOf(400, 403)) "Kunci API ditolak atau kuota habis"
                else "YouTube error ${http.responseCode}"
            )
            return JSONObject(http.inputStream.bufferedReader().use { it.readText() })
        } finally {
            http.disconnect()
        }
    }

    suspend fun search(query: String, key: String): List<Video> = withContext(Dispatchers.IO) {
        cache[query]?.let { return@withContext it }
        val api = "https://www.googleapis.com/youtube/v3"
        val found = get("$api/search?part=id&type=video&maxResults=25&q=${Uri.encode(query)}", key)
            .getJSONArray("items")
        val ids = (0 until found.length()).joinToString(",") {
            found.getJSONObject(it).getJSONObject("id").getString("videoId")
        }
        if (ids.isEmpty()) return@withContext emptyList<Video>()
        // Durasi dan jumlah tayangan hanya ada di panggilan videos.
        val items = get("$api/videos?part=snippet,contentDetails,statistics&id=$ids", key).getJSONArray("items")
        val videos = List(items.length()) {
            val o = items.getJSONObject(it)
            val s = o.getJSONObject("snippet")
            Video(
                o.getString("id"), s.getString("title"), s.getString("channelTitle"),
                duration(o.getJSONObject("contentDetails").optString("duration")),
                views(o.optJSONObject("statistics")?.optLong("viewCount") ?: 0),
                s.getJSONObject("thumbnails").getJSONObject("medium").getString("url")
            )
        }
        cache[query] = videos
        videos
    }

    /** PT1H4M51S menjadi 1:04:51. */
    fun duration(iso: String): String {
        fun part(u: Char) = Regex("(\\d+)$u").find(iso.substringAfter('T', ""))?.groupValues?.get(1)?.toInt() ?: 0
        val days = Regex("(\\d+)D").find(iso)?.groupValues?.get(1)?.toInt() ?: 0
        val h = days * 24 + part('H')
        val ms = "%02d".format(part('S'))
        return if (h > 0) "$h:${"%02d".format(part('M'))}:$ms" else "${part('M')}:$ms"
    }

    fun views(n: Long) = when {
        n >= 1_000_000_000 -> "${n / 1_000_000_000} M"
        n >= 1_000_000 -> "${n / 1_000_000} jt"
        n >= 1_000 -> "${n / 1_000} rb"
        else -> "$n"
    } + " tayangan"
}
