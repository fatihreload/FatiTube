package com.fatitube.app.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.fatitube.app.*

@Composable
fun ArchiveResults(query: String) {
    var results by remember(query) { mutableStateOf<List<Entry>?>(null) }
    var failed by remember(query) { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var opened by remember(query) { mutableStateOf<Entry?>(null) }
    var choose by remember(query) { mutableStateOf<Entry?>(null) }

    LaunchedEffect(query, attempt) {
        failed = false
        try { results = Archive.search(query) }
        catch (e: java.io.IOException) { failed = true }
        catch (e: org.json.JSONException) { failed = true }
    }

    choose?.let { DownloadDialog(it) { choose = null } }

    val entry = opened
    val list = results
    if (entry != null) {
        Detail(entry, { opened = null }) { choose = entry }
    } else Box(Modifier.fillMaxSize()) {
        when {
            failed -> TextButton({ attempt++ }, Modifier.align(Alignment.Center)) { Text("Gagal memuat. Coba lagi") }
            list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            list.isEmpty() -> Text("Tidak ada hasil. Coba tab Google atau YouTube.",
                Modifier.align(Alignment.Center).padding(24.dp), color = MaterialTheme.colorScheme.onBackground)
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { item ->
                    Row(
                        Modifier.fillMaxWidth().clickable { opened = item }.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(item.thumb, null, Modifier.size(132.dp, 76.dp).clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f).padding(start = 10.dp)) {
                            Text(item.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground)
                            Text("${item.creator.ifBlank { "Internet Archive" }} · ${item.views} unduhan",
                                maxLines = 1, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton({ choose = item }) {
                            Icon(Icons.Rounded.Download, "Unduh", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberFiles(id: String): State<List<MediaFile>?> =
    produceState<List<MediaFile>?>(null, id) {
        value = try { Archive.files(id) }
        catch (e: java.io.IOException) { emptyList() }
        catch (e: org.json.JSONException) { emptyList() }
    }

@Composable
private fun DownloadDialog(entry: Entry, close: () -> Unit) {
    val context = LocalContext.current
    val files by rememberFiles(entry.id)
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Pilih kualitas") },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text("Cek lisensi di archive.org sebelum memakai ulang.")
                val list = files
                if (list == null) CircularProgressIndicator()
                else if (list.isEmpty()) Text("Tidak ada file publik yang bisa diambil.")
                else list.forEach { file ->
                    TextButton({
                        Downloads.add(context.applicationContext, file.url, file.name, "FatiTube (Android)")
                        Toast.makeText(context, "Ditambahkan ke Putar, tab Unduhan", Toast.LENGTH_SHORT).show()
                        close()
                    }) { Text("${file.label}\n${file.name}") }
                }
            }
        },
        confirmButton = { TextButton(close) { Text("Tutup") } }
    )
}

/** Halaman video: pemutar di atas, judul, lalu tombol Unduh. */
@Composable
private fun Detail(entry: Entry, back: () -> Unit, download: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val files by rememberFiles(entry.id)
    val player = remember(entry.id) {
        ExoPlayer.Builder(context).setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true).build()
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(player, owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); player.release() }
    }
    LaunchedEffect(files) {
        // MP4 lebih dulu karena paling didukung.
        val list = files.orEmpty()
        val first = list.firstOrNull { it.label.startsWith("MP4") } ?: list.firstOrNull() ?: return@LaunchedEffect
        player.setMediaItem(MediaItem.fromUri(first.url))
        player.prepare()
    }
    BackHandler { back() }

    Column(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            factory = { PlayerView(it).apply { this.player = player } },
            update = { it.player = player },
            onRelease = { it.player = null }
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            IconButton(back) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(entry.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            Text(entry.creator, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Button(download, Modifier.fillMaxWidth()) { Text("Unduh") }
        }
    }
}
