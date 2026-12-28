package com.fatitube.app.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fatitube.app.Downloads
import com.fatitube.app.Status

@Composable
fun DownloadList() {
    val c = LocalContext.current.applicationContext
    LaunchedEffect(Unit) { Downloads.load(c) }
    val items by Downloads.items.collectAsState()
    if (items.isEmpty()) Glass(Modifier.fillMaxWidth()) { Text("Belum ada unduhan.", Modifier.padding(20.dp)) }
    items.forEach { item ->
        Glass(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val size = Formatter.formatShortFileSize(c, item.bytes) +
                    if (item.total > 0) " / " + Formatter.formatShortFileSize(c, item.total) else ""
                Text("${item.status.label}, $size", style = MaterialTheme.typography.bodySmall)
                val active = item.status == Status.RUNNING || item.status == Status.QUEUED
                if (item.status != Status.DONE && item.total > 0) {
                    LinearProgressIndicator({ item.bytes.toFloat() / item.total }, Modifier.fillMaxWidth())
                }
                Row {
                    if (active) TextButton({ Downloads.pause(c, item.id) }) { Text("Jeda") }
                    else if (item.status != Status.DONE) TextButton({ Downloads.start(c, item.id) }) {
                        Text(if (item.status == Status.FAILED) "Coba lagi" else "Lanjutkan")
                    }
                    TextButton({ Downloads.remove(c, item.id) }) {
                        Text(if (item.status == Status.DONE) "Hapus" else "Batalkan")
                    }
                }
            }
        }
    }
}
