package com.fatitube.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fatitube.app.MainViewModel
import com.fatitube.app.BrowserHistory
import com.fatitube.app.ThemeMode
import com.fatitube.app.Downloads
import com.fatitube.app.Status

private enum class Menu(val title: String, val icon: ImageVector) {
    DISCOVER("Unduh", Icons.Rounded.Search),
    PLAY("Putar", Icons.Rounded.VideoLibrary),
    SETTINGS("Pengaturan", Icons.Rounded.Settings)
}

@Composable
fun FatiApp(vm: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(Menu.DISCOVER) }
    var downloads by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = tab != Menu.DISCOVER) { tab = Menu.DISCOVER }

    var playing by rememberSaveable { mutableStateOf<String?>(null) }
    var playingUrl by rememberSaveable { mutableStateOf<String?>(null) }
    val stream = playingUrl
    if (stream != null) {
        DirectPlayerScreen(stream) { playingUrl = null }
        return
    }
    val current = playing
    if (current != null) {
        PlayerScreen(current) { playing = null }
        return
    }

    LiquidBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Crossfade(tab, Modifier.weight(1f), label = "menu") { current ->
                if (current == Menu.DISCOVER) DiscoverScreen(vm) { playingUrl = it }
                else Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (current == Menu.PLAY) {
                        TabRow(if (downloads) 1 else 0, containerColor = Color.Transparent) {
                            androidx.compose.material3.Tab(!downloads, { downloads = false }, text = { Text("Koleksi") })
                            androidx.compose.material3.Tab(downloads, { downloads = true }, text = { Text("Unduhan") })
                        }
                        if (downloads) DownloadList() else Library { playing = it }
                    } else SettingsScreen(vm)
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                NavBar(tab) { tab = it }
            }
        }
    }
}

@Composable
private fun ThemePicker(vm: MainViewModel) {
    Glass(Modifier.fillMaxWidth()) {
        Text("Tampilan", Modifier.padding(20.dp, 16.dp), style = MaterialTheme.typography.titleMedium)
        ThemeMode.entries.forEach { mode ->
            Row(
                Modifier.fillMaxWidth()
                    .selectable(vm.themeMode == mode, role = Role.RadioButton) { vm.updateTheme(mode) }
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(mode.label, Modifier.weight(1f))
                RadioButton(vm.themeMode == mode, onClick = null)
            }
        }
    }
}

@Composable
private fun NavBar(selected: Menu, onSelect: (Menu) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    LaunchedEffect(Unit) { Downloads.load(context) }
    val items by Downloads.items.collectAsState()
    val active = items.count { it.status == Status.RUNNING || it.status == Status.QUEUED }
    Glass(Modifier.fillMaxWidth().padding(vertical = 8.dp), corner = 32.dp) {
        Row(Modifier.padding(6.dp)) {
            Menu.entries.forEach { item ->
                val chosen = item == selected
                val pill by animateColorAsState(
                    if (chosen) Violet.copy(alpha = 0.28f) else Color.Transparent, label = "pill"
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(pill)
                        .selectable(chosen, role = Role.Tab) { onSelect(item) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BadgedBox(badge = {
                        if (item == Menu.PLAY && active > 0) Badge { Text("$active") }
                    }) { Icon(item.icon, null) }
                    Text(item.title, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(vm: MainViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    var refresh by remember { mutableIntStateOf(0) }
    val history = remember(refresh) { BrowserHistory.list(context) }

    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsHeading("Tampilan", "Atur tampilan FatiTube")
        ThemePicker(vm)
        YouTubeKeyCard()

        SettingsHeading("Privasi dan keamanan", "Kontrol perlindungan saat menjelajah")
        Glass(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("AdBlock Browser", fontWeight = FontWeight.SemiBold)
                    Text("Blokir permintaan dari domain iklan yang dikenal.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = vm.adBlockEnabled, onCheckedChange = vm::updateAdBlock)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            Column(Modifier.padding(horizontal = 18.dp, vertical = 13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(8.dp))
                    Text("Tentang pemblokiran", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    "Filter bekerja pada permintaan domain iklan dan pelacak di browser FatiTube. Iklan video YouTube yang terintegrasi dengan streaming tidak dijamin terblokir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SettingsHeading("Browser", "Riwayat dan aktivitas penjelajahan")
        Glass(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Riwayat browser", fontWeight = FontWeight.SemiBold)
                    Text("${history.size} halaman tersimpan", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(
                    onClick = { BrowserHistory.clear(context); refresh++ },
                    enabled = history.isNotEmpty()
                ) { Text("Hapus") }
            }
            if (history.isEmpty()) {
                Text("Belum ada riwayat penjelajahan.", Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                history.take(5).forEach { visit ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Language, null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(visit.title.ifBlank { visit.url }, maxLines = 1, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        SettingsHeading("Penyimpanan dan download", "Informasi penyimpanan lokal")
        Glass(Modifier.fillMaxWidth()) {
            SettingsInfoRow(Icons.Rounded.Download, "Lokasi unduhan", "Penyimpanan unduhan Android")
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            SettingsInfoRow(Icons.Rounded.Storage, "Database", "Data disimpan secara lokal di perangkat")
        }

        SettingsHeading("Tentang", "Informasi aplikasi")
        Glass(Modifier.fillMaxWidth()) {
            SettingsInfoRow(Icons.Rounded.PlayCircle, "FatiTube", "Versi 0.9 · Android")
            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))
            SettingsInfoRow(Icons.Rounded.Security, "Privasi", "Tidak menggunakan server akun sendiri")
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SettingsHeading(title: String, subtitle: String) {
    Column(Modifier.padding(start = 4.dp, top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsInfoRow(icon: ImageVector, title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
