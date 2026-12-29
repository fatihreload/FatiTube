package com.fatitube.app

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Entry(val id: String, val title: String, val creator: String, val views: Long) {
    val thumb get() = "https://archive.org/services/img/$id"
}

data class MediaFile(val url: String, val name: String, val label: String, val video: Boolean)

/** API publik Internet Archive, tanpa kunci dan tanpa server sendiri. */
object Archive {
    private suspend fun json(url: String) = withContext(Dispatchers.IO) {
        val http = URL(url).openConnection() as HttpURLConnection
        try {
            http.connectTimeout = 15_000
            http.readTimeout = 20_000
            JSONObject(http.inputStream.bufferedReader().use { it.readText() })
        } finally {
            http.disconnect()
        }
    }

    suspend fun search(query: String): List<Entry> {
        val words = query.replace(Regex("[^\\p{L}\\p{N} ]"), " ").lowercase().trim()
        if (words.isEmpty()) return emptyList()
        val q = Uri.encode("($words) AND mediatype:(movies OR audio) AND -access-restricted-item:true")
        val docs = json(
            "https://archive.org/advancedsearch.php?q=$q&fl[]=identifier&fl[]=title" +
                "&fl[]=creator&fl[]=downloads&rows=40&output=json"
        ).getJSONObject("response").getJSONArray("docs")
        return List(docs.length()) {
            val o = docs.getJSONObject(it)
            Entry(o.getString("identifier"), o.optString("title", o.getString("identifier")),
                o.optString("creator"), o.optLong("downloads"))
        }
    }

    /** Hanya berkas publik. Item dan berkas terbatas tidak ditampilkan. */
    suspend fun files(id: String): List<MediaFile> {
        val root = json("https://archive.org/metadata/${Uri.encode(id)}")
        if (root.optJSONObject("metadata")?.optString("access-restricted-item") == "true") return emptyList()
        val list = root.optJSONArray("files") ?: return emptyList()
        return (0 until list.length()).mapNotNull {
            val o = list.getJSONObject(it)
            val name = o.getString("name")
            val ext = name.substringAfterLast('.').lowercase()
            val video = ext in listOf("mp4", "webm", "m4v")
            if (o.optString("private") == "true" || (!video && ext !in listOf("mp3", "m4a", "ogg", "flac"))) null
            else {
                val height = o.optString("height").toIntOrNull()?.takeIf { video }?.let { h -> " · ${h}p" }.orEmpty()
                val size = o.optString("size").toLongOrNull()?.let { s -> " · ${s / 1_048_576} MB" }.orEmpty()
                MediaFile(
                    "https://archive.org/download/${Uri.encode(id)}/${Uri.encode(name, "/")}",
                    name.substringAfterLast('/').replace(Regex("[^\\w. -]"), "_").takeLast(80),
                    ext.uppercase() + height + size, video
                )
            }
        }.sortedByDescending { it.video }
    }
}
