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

private enum class Tab(val title: String, val icon: ImageVector) {
    HOME("Beranda", Icons.Rounded.Home),
    BROWSER("Browser", Icons.Rounded.Language),
    DOWNLOAD("Download", Icons.Rounded.Download),
    LIBRARY("Koleksi", Icons.Rounded.VideoLibrary),
    SETTINGS("Pengaturan", Icons.Rounded.Settings)
}

@Composable
fun FatiApp(vm: MainViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }

    val open: (String) -> Unit = { vm.pendingUrl = it; tab = Tab.BROWSER }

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
            if (tab != Tab.BROWSER) {
                Text(
                    if (tab == Tab.HOME) "FatiTube" else tab.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
            Crossfade(
                tab,
                Modifier.weight(1f).then(if (tab == Tab.BROWSER) Modifier else Modifier.padding(horizontal = 16.dp)),
                label = "tab"
            ) { current ->
                if (current == Tab.BROWSER) BrowserScreen(vm) { playingUrl = it }
                else Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (current) {
                        Tab.HOME -> {
                            HomeSearch(open)
                            Info(Icons.Rounded.VideoLibrary, "Mesin video FatiTube", "Putar dan unduh tautan media langsung dari sumber yang mengizinkan. YouTube dan platform lain tetap mengikuti batasan resminya.") { tab = Tab.BROWSER }
                            Info(Icons.Rounded.Download, "Unduhan", "Lihat antrean unduhan.") { tab = Tab.DOWNLOAD }
                            Info(Icons.Rounded.VideoLibrary, "Koleksi", "Video dan audio tersimpan.") { tab = Tab.LIBRARY }
                        }
                        Tab.BROWSER -> Unit
                        Tab.DOWNLOAD -> DownloadList()
                        Tab.LIBRARY -> Library { playing = it }
                        Tab.SETTINGS -> SettingsScreen(vm)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                NavBar(tab) { tab = it }
            }
        }
    }
}

@Composable
private fun Info(icon: ImageVector, title: String, body: String, onClick: (() -> Unit)? = null) {
    Glass(Modifier.fillMaxWidth()) {
        val click = if (onClick != null) Modifier.selectable(false, role = Role.Button, onClick = onClick) else Modifier
        Row(click.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(body, style = MaterialTheme.typography.bodyMedium)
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
private fun NavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Glass(Modifier.fillMaxWidth().padding(vertical = 8.dp), corner = 32.dp) {
        Row(Modifier.padding(6.dp)) {
            Tab.entries.forEach { item ->
                val active = item == selected
                val pill by animateColorAsState(
                    if (active) Violet.copy(alpha = 0.28f) else Color.Transparent, label = "pill"
                )
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(26.dp)).background(pill)
                        .selectable(active, role = Role.Tab) { onSelect(item) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(item.icon, null)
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
            SettingsInfoRow(Icons.Rounded.PlayCircle, "FatiTube", "Versi 0.5 · Android")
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
