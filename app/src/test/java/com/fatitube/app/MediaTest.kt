package com.fatitube.app

import org.junit.Assert.*
import org.junit.Test

class MediaTest {
    @Test fun fileLangsungDikenali() = assertTrue(Media.isMedia("https://contoh.org/a/Video.MP4?x=1"))
    @Test fun platformDitolak() {
        assertFalse(Media.isMedia("https://r1.googlevideo.com/a.mp4"))
        assertTrue(Media.blocked("https://m.youtube.com/watch"))
        assertFalse(Media.blocked("https://bukanyoutube.com/"))
    }
    @Test fun namaAman() = assertEquals("lagu_20a.mp3", Media.fileName("https://x.org/lagu%20a.mp3"))
}
