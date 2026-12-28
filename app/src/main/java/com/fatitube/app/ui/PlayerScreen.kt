package com.fatitube.app.ui

import android.content.ComponentName
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.PlayerView
import com.fatitube.app.Downloads
import com.fatitube.app.PlaybackService
import com.fatitube.app.Status

@Composable
fun Library(onPlay: (String) -> Unit) {
    val c = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { Downloads.load(c) }
    val items by Downloads.items.collectAsState()
    val done = items.filter { it.status == Status.DONE }
    if (done.isEmpty()) Glass(Modifier.fillMaxWidth()) {
        Text("Koleksi masih kosong. Unduh file lewat Browser.", Modifier.padding(20.dp))
    }
    done.forEach { item ->
        Glass(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item.name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconButton({ onPlay(item.id) }) { Icon(Icons.Rounded.PlayArrow, "Putar ${item.name}") }
            }
        }
    }
}

@Composable
fun PlayerScreen(startId: String, close: () -> Unit) {
    val c = LocalContext.current.applicationContext
    var player by remember { mutableStateOf<MediaController?>(null) }

    DisposableEffect(startId) {
        val future = MediaController.Builder(
            c, SessionToken(c, ComponentName(c, PlaybackService::class.java))
        ).buildAsync()
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(c, "File tidak bisa diputar", Toast.LENGTH_LONG).show()
            }
        }
        future.addListener({
            if (!future.isCancelled) runCatching { future.get() }.onSuccess { controller ->
                controller.addListener(listener)
                if (controller.currentMediaItem?.mediaId != startId) {
                    Downloads.load(c)
                    val done = Downloads.items.value.filter { it.status == Status.DONE }
                    val list = done.map {
                        MediaItem.Builder().setMediaId(it.id)
                            .setMediaMetadata(MediaMetadata.Builder().setTitle(it.name).build())
                            .build()
                    }
                    val start = done.indexOfFirst { it.id == startId }.coerceAtLeast(0)
                    controller.setMediaItems(list, start, 0L)
                    controller.prepare()
                }
                controller.play()
                player = controller
            }
        }, ContextCompat.getMainExecutor(c))
        onDispose {
            player?.removeListener(listener)
            player = null
            MediaController.releaseFuture(future)
        }
    }

    // Menutup pemutar: video dijeda, audio tetap jalan (kontrol ada di notifikasi).
    val leave = {
        player?.let { if (it.videoSize.width > 0) it.pause() }
        close()
    }
    BackHandler { leave() }

    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        IconButton({ leave() }) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
        AndroidView(
            modifier = Modifier.fillMaxWidth().weight(1f),
            factory = { PlayerView(it).apply { controllerShowTimeoutMs = 4000; keepScreenOn = true } },
            update = { it.player = player },
            onRelease = { it.player = null }
        )
    }
}
