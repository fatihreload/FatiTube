package com.fatitube.app

import android.net.Uri

/**
 * Safe direct-media resolver. It accepts ordinary HTTPS media-file URLs only;
 * it does not extract streams from platform pages or bypass DRM/access controls.
 */
data class ResolvedVideo(
    val url: String,
    val title: String,
    val mimeType: String
)

object VideoEngine {
    private val videoExtensions = setOf("mp4", "webm", "m4v", "mov")
    private val audioExtensions = setOf("mp3", "m4a", "aac", "ogg", "wav", "flac")
    private val blockedHosts = setOf(
        "youtube.com", "youtu.be", "googlevideo.com", "youtube-nocookie.com",
        "tiktok.com", "tiktokcdn.com", "tiktokv.com", "instagram.com", "cdninstagram.com"
    )

    fun resolve(input: String): ResolvedVideo? {
        val uri = runCatching { Uri.parse(input.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (blockedHosts.any { host == it || host.endsWith(".$it") }) return null
        val ext = uri.lastPathSegment?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val mime = when {
            ext in videoExtensions -> "video/*"
            ext in audioExtensions -> "audio/*"
            else -> return null
        }
        val title = uri.lastPathSegment.orEmpty().ifBlank { "Media FatiTube" }
        return ResolvedVideo(uri.toString(), title, mime)
    }
}
