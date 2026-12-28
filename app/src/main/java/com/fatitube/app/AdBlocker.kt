package com.fatitube.app

import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.URI

/** Pemblokir permintaan ke domain iklan/pelacak yang dikenal pada WebView FatiTube. */
object AdBlocker {
    private val blockedHosts = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com",
        "pagead2.googlesyndication.com", "adnxs.com", "adsrvr.org", "adform.net", "taboola.com",
        "outbrain.com", "criteo.com", "scorecardresearch.com", "amazon-adsystem.com",
        "zedo.com", "popads.net", "propellerads.com", "exoclick.com", "adsterra.com",
        "tracking.google.com", "app-measurement.com", "hotjar.com", "clarity.ms"
    )

    fun shouldBlock(url: String): Boolean {
        val host = runCatching { URI(url).host?.lowercase()?.trimEnd('.') }.getOrNull() ?: return false
        return blockedHosts.any { host == it || host.endsWith(".$it") }
    }

    fun emptyResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain", "utf-8", 204, "No Content", emptyMap(), ByteArrayInputStream(ByteArray(0))
    )
}
