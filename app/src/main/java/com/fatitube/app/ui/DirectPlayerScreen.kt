package com.fatitube.app.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.fatitube.app.Downloads
import com.fatitube.app.Media
import com.fatitube.app.VideoEngine

@Composable
fun DirectPlayerScreen(url: String, close: () -> Unit) {
    val context = LocalContext.current
    val resolved = remember(url) { VideoEngine.resolve(url) }
    var player by remember { mutableStateOf<ExoPlayer?>(null) }
    BackHandler { close() }

    DisposableEffect(url) {
        val engine = resolved?.let {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(it.url))
                prepare()
                playWhenReady = true
            }
        }
        player = engine
        onDispose {
            engine?.release()
            player = null
        }
    }

    Column(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = close) {
                Icon(Icons.Rounded.ArrowBack, "Kembali", tint = Color.White)
            }
            Text(
                resolved?.title ?: "Tautan tidak didukung",
                Modifier.weight(1f), color = Color.White, maxLines = 1
            )
            IconButton(onClick = {
                val media = resolved
                if (media != null) {
                    Downloads.add(context.applicationContext, media.url, Media.fileName(media.url), "FatiTube")
                    Toast.makeText(context, "Unduhan ditambahkan", Toast.LENGTH_SHORT).show()
                }
            }, enabled = resolved != null) {
                Icon(Icons.Rounded.Download, "Unduh", tint = Color.White)
            }
        }
        if (resolved == null) {
            Text(
                "FatiTube saat ini memutar tautan HTTPS langsung ke berkas MP4, WebM, MP3, dan format sejenis dari sumber yang mengizinkan akses. Halaman YouTube/TikTok/Instagram tidak dapat diubah menjadi tautan unduhan oleh mesin ini.",
                Modifier.padding(20.dp), color = Color.White
            )
        } else {
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { PlayerView(it).apply { useController = true; keepScreenOn = true } },
                update = { it.player = player },
                onRelease = { it.player = null }
            )
            Text(
                "Pemutaran langsung dari sumber yang menyediakan berkas media. Kualitas mengikuti sumber.",
                Modifier.padding(16.dp), color = Color.LightGray,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
