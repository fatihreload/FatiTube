package com.fatitube.app

import org.junit.Assert.*
import org.junit.Test

class VideoEngineTest {
    @Test fun acceptsDirectHttpsVideoFile() {
        val result = VideoEngine.resolve("https://cdn.example.org/media/sample.mp4")
        assertNotNull(result)
        assertEquals("video/*", result?.mimeType)
    }

    @Test fun acceptsDirectHttpsAudioFile() {
        val result = VideoEngine.resolve("https://cdn.example.org/audio/sample.mp3")
        assertNotNull(result)
        assertEquals("audio/*", result?.mimeType)
    }

    @Test fun rejectsPlatformPagesAndStreams() {
        assertNull(VideoEngine.resolve("https://www.youtube.com/watch?v=abc"))
        assertNull(VideoEngine.resolve("https://youtu.be/abc"))
        assertNull(VideoEngine.resolve("https://cdn.example.org/watch?id=abc"))
    }

    @Test fun rejectsInsecureHttp() {
        assertNull(VideoEngine.resolve("http://cdn.example.org/media/sample.mp4"))
    }
}
