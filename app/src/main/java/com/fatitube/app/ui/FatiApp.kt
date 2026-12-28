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
    val current = playing
    if (current != null) {
        PlayerScreen(current) { playing = null }
        return
    }

    LiquidBackground {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
            Text(
                if (tab == Tab.HOME) "FatiTube" else tab.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(vertical = 14.dp)
            )
            Crossfade(tab, Modifier.weight(1f), label = "tab") { current ->
                if (current == Tab.BROWSER) BrowserScreen(vm)
                else Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (current) {
                        Tab.HOME -> {
                            HomeSearch(open)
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
            NavBar(tab) { tab = it }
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
    ThemePicker(vm)
    Spacer(Modifier.height(12.dp))
    Glass(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("AdBlock Browser", fontWeight = FontWeight.SemiBold)
                Text("Blokir domain iklan dan pelacak yang dikenal.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = vm.adBlockEnabled, onCheckedChange = vm::updateAdBlock)
        }
        Text("Catatan: pemblokiran ini tidak menjamin iklan video YouTube hilang. Iklan yang disajikan langsung oleh platform tidak selalu dapat difilter.",
            Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(12.dp))
    var refresh by remember { mutableIntStateOf(0) }
    val history = remember(refresh) { BrowserHistory.list(context) }
    Glass(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Riwayat browser", fontWeight = FontWeight.SemiBold)
                Text("${history.size} halaman terakhir", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = { BrowserHistory.clear(context); refresh++ }) { Text("Hapus") }
        }
        history.take(12).forEach { visit ->
            Text(visit.title.ifBlank { visit.url }, Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                maxLines = 1, style = MaterialTheme.typography.bodySmall)
        }
    }
}
