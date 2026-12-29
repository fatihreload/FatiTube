package com.fatitube.app

import org.junit.Assert.assertEquals
import org.junit.Test

class YouTubeTest {
    @Test fun durasi() {
        assertEquals("1:04:51", YouTube.duration("PT1H4M51S"))
        assertEquals("6:00", YouTube.duration("PT6M"))
    }
    @Test fun tayangan() = assertEquals("46 jt tayangan", YouTube.views(46_200_000))
}
