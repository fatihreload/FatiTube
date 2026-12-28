package com.fatitube.app

import java.net.URI

object Media {
    // Platform yang tidak mengizinkan pengunduhan.
    private val blockedHosts = listOf(
        "youtube.com", "youtu.be", "googlevideo.com", "ytimg.com", "youtube-nocookie.com",
        "tiktok.com", "tiktokcdn.com", "tiktokcdn-us.com", "tiktokv.com", "byteoversea.com",
        "instagram.com", "cdninstagram.com", "facebook.com", "fbcdn.net"
    )
    private val extensions = listOf(".mp4", ".webm", ".m4v", ".mp3", ".m4a", ".ogg", ".wav", ".flac")

    fun blocked(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase() }.getOrNull() ?: return false
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }

    fun isMedia(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#').lowercase()
        return url.startsWith("https://") && !blocked(url) && extensions.any { path.endsWith(it) }
    }

    fun fileName(url: String): String =
        url.substringBefore('?').substringBefore('#').substringAfterLast('/')
            .replace(Regex("[^\\w. -]"), "_").takeLast(80).ifBlank { "media" }
}
