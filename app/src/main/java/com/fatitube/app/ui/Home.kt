@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.fatitube.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.fatitube.app.MainViewModel
import com.fatitube.app.Urls
import com.fatitube.app.YouTube
import java.net.URLEncoder

private enum class Page { HOME, SEARCH, WEB }

private val siteList = listOf(
    "YouTube" to "https://m.youtube.com",
    "TikTok" to "https://www.tiktok.com",
    "Instagram" to "https://www.instagram.com",
    "Facebook" to "https://m.facebook.com",
    "Arsip" to "https://archive.org",
    "Commons" to "https://commons.wikimedia.org"
)

private fun resultUrl(tab: String, query: String): String {
    val q = URLEncoder.encode(query, "UTF-8")
    return when (tab) {
        "Google" -> "https://www.google.com/search?q=$q"
        "YouTube" -> Urls.videoSearch(query)
        "Instagram" -> "https://www.google.com/search?q=site%3Ainstagram.com+$q"
        "TikTok" -> "https://www.tiktok.com/search?q=$q"
        "Facebook" -> "https://www.google.com/search?q=site%3Afacebook.com+$q"
        else -> Urls.fromInput(query)
    }
}

private fun prefs(c: Context) = c.getSharedPreferences("search", Context.MODE_PRIVATE)
private fun readRecent(c: Context) =
    prefs(c).getString("recent", "").orEmpty().split('\n').filter { it.isNotBlank() }
private fun writeRecent(c: Context, list: List<String>) =
    prefs(c).edit().putString("recent", list.take(20).joinToString("\n")).apply()

@Composable
fun DiscoverScreen(vm: MainViewModel, onPlayUrl: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var query by rememberSaveable { mutableStateOf("") }
    var searched by rememberSaveable { mutableStateOf("") }
    var resultTab by rememberSaveable { mutableStateOf("Semua") }
    var watching by rememberSaveable { mutableStateOf(false) }
    var recent by remember { mutableStateOf(readRecent(context)) }

    fun saveRecent(list: List<String>) { recent = list.take(20); writeRecent(context, list) }
    fun browse(url: String) { vm.pendingUrl = url; page = Page.WEB }
    fun search(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        query = clean; searched = clean; resultTab = "Semua"; watching = false
        saveRecent(listOf(clean) + recent.filter { it != clean })
        val url = Urls.fromInput(clean)
        if (url.startsWith("https://www.google.com/search")) page = Page.WEB else browse(url)
    }

    BackHandler(enabled = page != Page.HOME) {
        if (watching) watching = false else page = Page.HOME
    }

    Column(Modifier.fillMaxSize()) {
        when (page) {
            Page.HOME -> {
                Row(Modifier.fillMaxWidth(), Arrangement.Center) {
                    TextButton({}) { Text("Cari", fontWeight = FontWeight.Bold) }
                    TextButton({ searched = ""; browse("https://m.youtube.com") }) { Text("YouTube") }
                    TextButton({ searched = ""; browse("https://music.youtube.com") }) { Text("Musik") }
                    TextButton({ query = ""; page = Page.SEARCH }) { Text("Lainnya") }
                }
                Spacer(Modifier.weight(0.6f))
                Text(
                    "FatiTube", Modifier.align(Alignment.CenterHorizontally),
                    style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(28.dp))
                Glass(Modifier.fillMaxWidth().padding(horizontal = 16.dp), corner = 32.dp) {
                    Row(
                        Modifier.fillMaxWidth().clickable { query = ""; page = Page.SEARCH }
                            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Cari atau tempel tautan", Modifier.weight(1f))
                        Surface(shape = CircleShape, color = Violet, contentColor = Color.White) {
                            Icon(Icons.Rounded.Search, "Cari", Modifier.padding(10.dp))
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            }
            Page.SEARCH -> {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                TextField(
                    query, { query = it },
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).focusRequester(focus),
                    singleLine = true,
                    placeholder = { Text("Cari atau tempel tautan") },
                    leadingIcon = {
                        IconButton({ page = Page.HOME }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton({ query = "" }) { Icon(Icons.Rounded.Close, "Kosongkan") }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search(query) })
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                    if (query.isEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Pencarian terbaru", Modifier.weight(1f), color = MaterialTheme.colorScheme.onBackground)
                            IconButton({ saveRecent(emptyList()) }, enabled = recent.isNotEmpty()) {
                                Icon(Icons.Rounded.Delete, "Hapus semua")
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            recent.take(8).forEach { SuggestionChip({ search(it) }, { Text(it, maxLines = 1) }) }
                        }
                        Text(
                            "Lihat situs", Modifier.padding(top = 20.dp, bottom = 8.dp),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FlowRow(maxItemsInEachRow = 4) {
                            siteList.forEach { (name, url) ->
                                Column(
                                    Modifier.weight(1f).clickable { searched = ""; browse(url) }.padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Surface(Modifier.size(44.dp), CircleShape, color = Violet, contentColor = Color.White) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(name.take(1), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Text(name, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }
                    } else {
                        recent.filter { it.contains(query, ignoreCase = true) }.forEach { item ->
                            Row(
                                Modifier.fillMaxWidth().clickable { search(item) },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.History, null, tint = MaterialTheme.colorScheme.onBackground)
                                Text(item, Modifier.weight(1f).padding(horizontal = 12.dp), maxLines = 1,
                                    color = MaterialTheme.colorScheme.onBackground)
                                IconButton({ saveRecent(recent - item) }) { Icon(Icons.Rounded.Close, "Hapus") }
                            }
                        }
                    }
                }
            }
            Page.WEB -> {
                if (searched.isNotEmpty()) {
                    val tabs = listOf("Semua", "Arsip", "Google", "YouTube", "Instagram", "TikTok", "Facebook")
                    ScrollableTabRow(tabs.indexOf(resultTab), containerColor = Color.Transparent, edgePadding = 8.dp) {
                        tabs.forEach { name ->
                            Tab(resultTab == name, { resultTab = name
                                watching = false
                                if (name != "Semua" && name != "Arsip") browse(resultUrl(name, searched)) },
                                text = { Text(name) })
                        }
                    }
                }
                if (watching) TextButton({ watching = false }) { Text("← Kembali ke hasil") }
                Box(Modifier.weight(1f)) {
                    // Kata kunci tampil sebagai daftar media; tautan dan video terpilih dibuka di browser.
                    val words = Urls.fromInput(searched).startsWith("https://www.google.com/search")
                    val hasKey = YouTube.key(context).isNotEmpty()
                    if (words && resultTab == "Semua" && hasKey && vm.pendingUrl == null && !watching)
                        YouTubeResults(searched) { watching = true; vm.pendingUrl = it }
                    else if (words && (resultTab == "Arsip" || resultTab == "Semua" && !hasKey))
                        ArchiveResults(searched)
                    else BrowserScreen(vm, onPlayUrl)
                }
            }
        }
    }
}
