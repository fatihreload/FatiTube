package com.fatitube.app

import java.net.URLEncoder

object Urls {
    private fun encode(q: String) = URLEncoder.encode(q.trim(), "UTF-8")

    fun videoSearch(q: String) = "https://m.youtube.com/results?search_query=" + encode(q)

    /** Teks mirip alamat dibuka langsung, selain itu dicari di Google. */
    fun fromInput(input: String): String {
        val text = input.trim()
        return when {
            text.startsWith("https://", true) || text.startsWith("http://", true) -> text
            ' ' !in text && Regex("^[\\w-]+(\\.[\\w-]+)*\\.[a-zA-Z]{2,}([/?#:].*)?$").matches(text) -> "https://$text"
            else -> "https://www.google.com/search?q=" + encode(text)
        }
    }
}
