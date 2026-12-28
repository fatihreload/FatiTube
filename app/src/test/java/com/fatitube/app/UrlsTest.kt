package com.fatitube.app

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlsTest {
    @Test fun domainJadiHttps() = assertEquals("https://tiktok.com/@a", Urls.fromInput(" tiktok.com/@a "))
    @Test fun urlTetap() = assertEquals("http://contoh.id", Urls.fromInput("http://contoh.id"))
    @Test fun kataDicari() =
        assertEquals("https://www.google.com/search?q=lagu+santai", Urls.fromInput("lagu santai"))
    @Test fun skemaLainDicari() =
        assertEquals("https://www.google.com/search?q=javascript%3Aalert%281%29", Urls.fromInput("javascript:alert(1)"))
}
