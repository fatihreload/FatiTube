package com.fatitube.app.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.fatitube.app.Downloads
import com.fatitube.app.AdBlocker
import com.fatitube.app.BrowserHistory
import com.fatitube.app.Media
import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.fatitube.app.MainViewModel
import com.fatitube.app.Urls
import com.fatitube.app.VideoEngine

private val sites = listOf(
    "YouTube" to "https://m.youtube.com",
    "TikTok" to "https://www.tiktok.com",
    "Instagram" to "https://www.instagram.com"
)

@Composable
private fun SearchField(value: String, hint: String, onChange: (String) -> Unit, onGo: () -> Unit) {
    val focus = LocalFocusManager.current
    TextField(
        value, onChange, Modifier.fillMaxWidth(),
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = {
            if (value.isNotBlank()) { focus.clearFocus(); onGo() }
        }),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
        )
    )
}

@Composable
fun HomeSearch(open: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Cari") }
    val categories = listOf("Cari", "YouTube", "Musik", "Lainnya")

    fun search() {
        val q = query.trim()
        when (category) {
            "YouTube" -> open(if (q.isBlank()) "https://m.youtube.com" else Urls.videoSearch(q))
            "Musik" -> open(if (q.isBlank()) "https://music.youtube.com" else "https://music.youtube.com/search?q=" + android.net.Uri.encode(q))
            "Lainnya" -> open(if (q.isBlank()) "https://www.tiktok.com" else "https://www.google.com/search?q=" + android.net.Uri.encode(q))
            else -> open(if (q.isBlank()) "https://www.google.com" else "https://www.google.com/search?q=" + android.net.Uri.encode(q))
        }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            categories.forEach { item ->
                val selected = category == item
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).clickable { category = item }.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item, style = MaterialTheme.typography.titleSmall, color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.width(if (selected) 34.dp else 0.dp).height(3.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.primary))
                }
            }
        }

        Spacer(Modifier.height(42.dp))
        Text("FatiTube", style = MaterialTheme.typography.displaySmall, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
        Text(when (category) { "YouTube" -> "Temukan video favoritmu"; "Musik" -> "Temukan musik dan audio"; "Lainnya" -> "Jelajahi berbagai platform"; else -> "Cari video, musik, dan lainnya" }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))

        Spacer(Modifier.height(38.dp))
        Glass(Modifier.fillMaxWidth(), corner = 30.dp) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 8.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                TextField(value = query, onValueChange = { query = it }, modifier = Modifier.weight(1f), placeholder = { Text(when (category) { "YouTube" -> "Cari video YouTube"; "Musik" -> "Cari musik atau lagu"; "Lainnya" -> "Cari di web"; else -> "Apa yang ingin kamu cari?" }) }, singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { search() }), colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
                FilledIconButton(onClick = { search() }, modifier = Modifier.size(48.dp)) { Icon(Icons.Rounded.Search, contentDescription = "Cari") }
            }
        }

        Spacer(Modifier.height(24.dp))
        when (category) {
            "YouTube" -> HomeShortcut(Icons.Rounded.PlayCircle, "Buka YouTube") { open("https://m.youtube.com") }
            "Musik" -> HomeShortcut(Icons.Rounded.MusicNote, "Buka YouTube Music") { open("https://music.youtube.com") }
            "Lainnya" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeShortcut(Icons.Rounded.MusicVideo, "TikTok", Modifier.weight(1f)) { open("https://www.tiktok.com") }
                HomeShortcut(Icons.Rounded.CameraAlt, "Instagram", Modifier.weight(1f)) { open("https://www.instagram.com") }
            }
            else -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                HomeShortcut(Icons.Rounded.PlayCircle, "YouTube", Modifier.weight(1f)) { open("https://m.youtube.com") }
                HomeShortcut(Icons.Rounded.MusicNote, "Musik", Modifier.weight(1f)) { category = "Musik" }
                HomeShortcut(Icons.Rounded.Explore, "Lainnya", Modifier.weight(1f)) { category = "Lainnya" }
            }
        }

        Spacer(Modifier.height(72.dp))
        Glass(Modifier.fillMaxWidth(), corner = 22.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(10.dp))
                Text("Jelajahi dengan FatiTube", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun HomeShortcut(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Glass(modifier, corner = 20.dp) {
        TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 14.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(6.dp))
            Text(label, maxLines = 1, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(vm: MainViewModel, onPlay: (String) -> Unit) {
    val activity = LocalContext.current as Activity
    var web by remember { mutableStateOf<WebView?>(null) }
    var address by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(100) }
    var canBack by remember { mutableStateOf(false) }
    var canForward by remember { mutableStateOf(false) }
    var generation by remember { mutableIntStateOf(0) }
    var fullscreen by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    val found = remember { mutableStateListOf<Pair<String, String>>() }
    var choose by remember { mutableStateOf(false) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun detected(url: String, name: String = Media.fileName(url)) {
        if (found.none { it.first == url }) {
            if (found.size >= 20) found.removeAt(0)
            found.add(url to name)
        }
    }

    fun bars(hide: Boolean) {
        val c = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) c.hide(WindowInsetsCompat.Type.systemBars()) else c.show(WindowInsetsCompat.Type.systemBars())
    }
    fun exitFullscreen() {
        val view = fullscreen ?: return
        (activity.window.decorView as ViewGroup).removeView(view)
        fullscreen = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        bars(false)
    }

    BackHandler(enabled = canBack || fullscreen != null) {
        if (fullscreen != null) exitFullscreen() else web?.goBack()
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, web) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) web?.onPause()
            if (event == Lifecycle.Event.ON_RESUME) web?.onResume()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(web, vm.pendingUrl) {
        val view = web ?: return@LaunchedEffect
        vm.pendingUrl?.let { view.loadUrl(it); vm.pendingUrl = null }
    }

    if (choose) AlertDialog(
        onDismissRequest = { choose = false },
        title = { Text("Pilih file") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Unduh hanya konten yang diizinkan pemiliknya.")
                found.forEach { (url, name) ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(name, Modifier.weight(1f), maxLines = 2)
                        IconButton(
                            onClick = { choose = false; onPlay(url) },
                            enabled = VideoEngine.resolve(url) != null
                        ) {
                            Icon(Icons.Rounded.PlayArrow, "Putar $name")
                        }
                        IconButton(onClick = {
                            if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
                            Downloads.add(activity.applicationContext, url, name, web?.settings?.userAgentString.orEmpty())
                            choose = false
                            Toast.makeText(activity, "Ditambahkan ke Download", Toast.LENGTH_SHORT).show()
                        }) { Icon(Icons.Rounded.Download, "Unduh $name") }
                    }
                }
            }
        },
        confirmButton = { TextButton({ choose = false }) { Text("Tutup") } }
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Jelajahi", style = MaterialTheme.typography.headlineMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text("Temukan video favoritmu", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalIconButton(onClick = { choose = true }, enabled = found.isNotEmpty()) {
                Icon(Icons.Rounded.VideoLibrary, "Media terdeteksi")
            }
        }
        Glass(Modifier.fillMaxWidth(), corner = 24.dp) {
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Language, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp).size(21.dp))
                SearchField(address, "Cari atau ketik alamat", { address = it }) { web?.loadUrl(Urls.fromInput(address)) }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton({ web?.goBack() }, enabled = canBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Kembali") }
                IconButton({ web?.goForward() }, enabled = canForward) { Icon(Icons.AutoMirrored.Rounded.ArrowForward, "Maju") }
                IconButton({ if (progress < 100) web?.stopLoading() else web?.reload() }) {
                    if (progress < 100) Icon(Icons.Rounded.Close, "Berhenti") else Icon(Icons.Rounded.Refresh, "Muat ulang")
                }
                IconButton({ web?.loadUrl("https://www.google.com") }) { Icon(Icons.Rounded.Home, "Beranda browser") }
            }
            if (progress < 100) LinearProgressIndicator({ progress / 100f }, Modifier.fillMaxWidth())
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sites.forEach { (name, url) ->
                val icon = when (name) { "YouTube" -> Icons.Rounded.PlayCircle; "TikTok" -> Icons.Rounded.MusicNote; else -> Icons.Rounded.CameraAlt }
                FilledTonalButton(onClick = { web?.loadUrl(url) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp), modifier = Modifier.weight(1f)) {
                    Icon(icon, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp))
                    Text(name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp))) {
            key(generation) {
                AndroidView(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)), factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                                val target = r.url.toString()
                                if (VideoEngine.resolve(target) != null) { v.post { onPlay(target) }; return true }
                                return r.url.scheme !in listOf("http", "https")
                            }
                            @Deprecated("Deprecated in Android WebView API")
                            override fun shouldOverrideUrlLoading(v: WebView, url: String): Boolean {
                                if (VideoEngine.resolve(url) != null) { v.post { onPlay(url) }; return true }
                                return !url.startsWith("https://") && !url.startsWith("http://")
                            }
                            override fun onPageStarted(v: WebView, url: String, icon: Bitmap?) {
                                address = url; BrowserHistory.add(activity.applicationContext, url); found.clear()
                                if (Media.isMedia(url)) detected(url)
                            }
                            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
                                val url = r.url.toString()
                                if (vm.adBlockEnabled && AdBlocker.shouldBlock(url)) return AdBlocker.emptyResponse()
                                if (Media.isMedia(url)) v.post { detected(url) }
                                return null
                            }
                            override fun doUpdateVisitedHistory(v: WebView, url: String, reload: Boolean) {
                                address = url; canBack = v.canGoBack(); canForward = v.canGoForward()
                            }
                            override fun onRenderProcessGone(v: WebView, d: RenderProcessGoneDetail): Boolean {
                                vm.webState = null; vm.pendingUrl = address; v.tag = "crash"; web = null; generation++; return true
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(v: WebView, p: Int) { progress = p }
                            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                                exitFullscreen(); view.setBackgroundColor(android.graphics.Color.BLACK)
                                (activity.window.decorView as ViewGroup).addView(view, ViewGroup.LayoutParams(-1, -1))
                                fullscreen = view; fullscreenCallback = callback; bars(true)
                            }
                            override fun onHideCustomView() = exitFullscreen()
                        }
                        setDownloadListener { url, _, disposition, mime, _ ->
                            val type = mime.orEmpty(); val media = type.startsWith("video/") || type.startsWith("audio/") || Media.isMedia(url)
                            if (media && url.startsWith("https://") && !Media.blocked(url) && !Media.blocked(address)) {
                                detected(url, Media.fileName(URLUtil.guessFileName(url, disposition, mime))); choose = true
                            }
                        }
                        val restored = vm.webState?.let { restoreState(it) }
                        if (restored == null && vm.pendingUrl == null) loadUrl("https://www.google.com")
                        web = this
                    }
                }, onRelease = { view ->
                    exitFullscreen()
                    if (view.tag != "crash") vm.webState = Bundle().also { view.saveState(it) }
                    view.destroy()
                })
            }
            if (found.isNotEmpty() && !Media.blocked(address)) {
                Glass(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp), corner = 20.dp) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Media terdeteksi", style = MaterialTheme.typography.titleSmall)
                            Text("${found.size} berkas dari halaman ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { choose = true }) { Icon(Icons.Rounded.VideoLibrary, null); Spacer(Modifier.width(5.dp)); Text("Lihat") }
                        Button(onClick = {
                            val playable = found.lastOrNull { VideoEngine.resolve(it.first) != null }
                            if (playable != null) onPlay(playable.first) else choose = true
                        }) { Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(4.dp)); Text("Putar") }
                    }
                }
            }
        }
    }
}
