package com.fatitube.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.fatitube.app.Video
import com.fatitube.app.YouTube

@Composable
fun YouTubeResults(query: String, open: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val key = remember { YouTube.key(context) }
    var results by remember(query) { mutableStateOf<List<Video>?>(null) }
    var error by remember(query) { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(query, attempt) {
        error = null
        if (results == null) try { results = YouTube.search(query, key) }
        catch (e: java.io.IOException) { error = e.message ?: "Gagal memuat" }
        catch (e: org.json.JSONException) { error = "Jawaban YouTube tidak terbaca" }
    }

    Box(Modifier.fillMaxSize()) {
        val list = results
        val message = error
        when {
            message != null -> TextButton({ attempt++ }, Modifier.align(Alignment.Center)) {
                Text("$message. Coba lagi")
            }
            list == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            list.isEmpty() -> Text("Tidak ada hasil.", Modifier.align(Alignment.Center),
                color = MaterialTheme.colorScheme.onBackground)
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { video ->
                    Row(
                        Modifier.fillMaxWidth().clickable { open("https://m.youtube.com/watch?v=${video.id}") }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        AsyncImage(video.thumb, null, Modifier.size(156.dp, 88.dp).clip(RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(video.title, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground)
                            val muted = MaterialTheme.colorScheme.onSurfaceVariant
                            Text(video.channel, maxLines = 1, style = MaterialTheme.typography.bodySmall, color = muted)
                            Text("${video.duration} · ${video.views}", maxLines = 1,
                                style = MaterialTheme.typography.bodySmall, color = muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun YouTubeKeyCard() {
    val context = LocalContext.current.applicationContext
    var key by remember { mutableStateOf(YouTube.key(context)) }
    var saved by remember { mutableStateOf(false) }
    Glass(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Kunci YouTube Data API", fontWeight = FontWeight.SemiBold)
            TextField(key, { key = it; saved = false }, Modifier.fillMaxWidth(), singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
            TextButton({ YouTube.saveKey(context, key); saved = true }) {
                Text(if (saved) "Tersimpan" else "Simpan")
            }
        }
    }
}
