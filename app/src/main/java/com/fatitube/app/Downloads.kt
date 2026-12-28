package com.fatitube.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.webkit.CookieManager
import androidx.core.app.NotificationCompat
import androidx.work.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

enum class Status(val label: String) {
    QUEUED("Menunggu"), RUNNING("Mengunduh"), PAUSED("Dijeda"), DONE("Selesai"), FAILED("Gagal")
}

data class Item(
    val id: String, val url: String, val name: String, val agent: String,
    val status: Status = Status.QUEUED, val bytes: Long = 0, val total: Long = -1,
    val etag: String = ""
)

/** Daftar unduhan. Disimpan sebagai JSON sampai Room dipasang di Tahap 5. */
object Downloads {
    val items = MutableStateFlow<List<Item>>(emptyList())
    private var loaded = false
    private fun prefs(c: Context) = c.getSharedPreferences("downloads", Context.MODE_PRIVATE)
    fun file(c: Context, i: Item) = File(c.getExternalFilesDir(null) ?: c.filesDir, "${i.id}_${i.name}")

    @Synchronized fun load(c: Context) {
        if (loaded) return
        loaded = true
        val a = JSONArray(prefs(c).getString("list", "[]"))
        items.value = List(a.length()) { n ->
            val o = a.getJSONObject(n)
            Item(o.getString("id"), o.getString("url"), o.getString("name"), o.getString("agent"),
                Status.valueOf(o.getString("status")), o.getLong("bytes"), o.getLong("total"), o.getString("etag"))
        }
    }

    @Synchronized private fun save(c: Context, list: List<Item>) {
        items.value = list
        val a = JSONArray()
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("url", it.url).put("name", it.name).put("agent", it.agent)
                .put("status", it.status.name).put("bytes", it.bytes).put("total", it.total).put("etag", it.etag))
        }
        prefs(c).edit().putString("list", a.toString()).apply()
    }

    fun find(id: String) = items.value.firstOrNull { it.id == id }

    @Synchronized fun update(c: Context, id: String, change: (Item) -> Item) =
        save(c, items.value.map { if (it.id == id) change(it) else it })

    fun add(c: Context, url: String, name: String, agent: String) {
        load(c)
        val item = Item(System.currentTimeMillis().toString(), url, name, agent)
        synchronized(this) { save(c, listOf(item) + items.value) }
        start(c, item.id)
    }

    fun start(c: Context, id: String) {
        update(c, id) { it.copy(status = Status.QUEUED) }
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf("id" to id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(c).enqueueUniqueWork(id, ExistingWorkPolicy.REPLACE, request)
    }

    fun pause(c: Context, id: String) {
        WorkManager.getInstance(c).cancelUniqueWork(id)
        update(c, id) { it.copy(status = Status.PAUSED) }
    }

    /** Membatalkan atau menghapus: berkas ikut dihapus. */
    fun remove(c: Context, id: String) {
        WorkManager.getInstance(c).cancelUniqueWork(id)
        find(id)?.let { file(c, it).delete() }
        synchronized(this) { save(c, items.value.filterNot { it.id == id }) }
    }
}

class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    companion object { private val locks = ConcurrentHashMap<String, Mutex>() }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val c = applicationContext
        val id = inputData.getString("id") ?: return@withContext Result.failure()
        Downloads.load(c)
        // Satu penulis per berkas, walau jeda dan lanjut ditekan cepat.
        locks.getOrPut(id) { Mutex() }.withLock {
            val item = Downloads.find(id) ?: return@withLock Result.success()
            runCatching { setForeground(notice(item)) }
            try {
                download(item)
                Result.success()
            } catch (e: IOException) {
                if (isStopped) Result.failure()
                else if (runAttemptCount < 4) {
                    Downloads.update(c, id) { it.copy(status = Status.QUEUED) }
                    Result.retry()
                } else fail(id)
            } catch (e: SecurityException) {
                fail(id)
            }
        }
    }

    private fun fail(id: String): Result {
        if (!isStopped) Downloads.update(applicationContext, id) { it.copy(status = Status.FAILED) }
        return Result.failure()
    }

    private fun download(item: Item) {
        val c = applicationContext
        val file = Downloads.file(c, item)
        var have = if (file.exists()) file.length() else 0L
        val http = URL(item.url).openConnection() as HttpURLConnection
        try {
            http.connectTimeout = 20_000
            http.readTimeout = 30_000
            http.setRequestProperty("User-Agent", item.agent)
            http.setRequestProperty("Accept-Encoding", "identity")
            CookieManager.getInstance().getCookie(item.url)?.let { http.setRequestProperty("Cookie", it) }
            if (have > 0) {
                http.setRequestProperty("Range", "bytes=$have-")
                if (item.etag.isNotEmpty()) http.setRequestProperty("If-Range", item.etag)
            }
            val code = http.responseCode
            if (Media.blocked(http.url.toString())) throw SecurityException("Sumber ditolak")
            if (code == 416 && have == item.total) return finish(item.id, have)
            if (code == 416) { file.delete(); throw IOException("Ulang dari awal") }
            if (code != 200 && code != 206) throw IOException("HTTP $code")
            // Halaman web atau daftar putar, bukan berkas media.
            val type = http.contentType.orEmpty().lowercase()
            if (type.startsWith("text/") || "mpegurl" in type) throw SecurityException("Bukan media")

            val resume = code == 206
            if (resume && http.getHeaderField("Content-Range")?.startsWith("bytes $have-") != true) {
                file.delete(); throw IOException("Rentang tidak cocok")
            }
            if (!resume) have = 0
            val length = http.contentLengthLong
            val total = if (length >= 0) have + length else -1
            val etag = http.getHeaderField("ETag")?.takeUnless { it.startsWith("W/") }.orEmpty()
            Downloads.update(c, item.id) {
                if (isStopped) it else it.copy(status = Status.RUNNING, bytes = have, total = total, etag = etag)
            }
            var last = 0L
            http.inputStream.use { input ->
                FileOutputStream(file, resume).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (!isStopped) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        output.write(buffer, 0, n)
                        have += n
                        val now = System.currentTimeMillis()
                        if (now - last > 700) {
                            last = now
                            Downloads.update(c, item.id) { it.copy(bytes = have) }
                        }
                    }
                }
            }
            if (isStopped) return
            if (total >= 0 && have < total) throw IOException("Terputus")
            finish(item.id, have)
        } finally {
            http.disconnect()
        }
    }

    private fun finish(id: String, size: Long) {
        if (!isStopped) Downloads.update(applicationContext, id) {
            it.copy(status = Status.DONE, bytes = size, total = size)
        }
    }

    private fun notice(item: Item): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("unduhan", "Unduhan", NotificationManager.IMPORTANCE_LOW)
        )
        val note = NotificationCompat.Builder(applicationContext, "unduhan")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("Mengunduh").setContentText(item.name).setOngoing(true).build()
        val number = item.id.hashCode()
        return if (Build.VERSION.SDK_INT >= 29)
            ForegroundInfo(number, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(number, note)
    }
}
