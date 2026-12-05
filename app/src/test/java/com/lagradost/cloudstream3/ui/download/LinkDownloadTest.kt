package com.lagradost.cloudstream3.ui.download

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkDownloadTest {
    @Test
    fun `recognises youtube hosts without accepting lookalikes`() {
        assertTrue(LinkDownload.isYoutubeHost("www.youtube.com"))
        assertTrue(LinkDownload.isYoutubeHost("YOUTU.BE"))
        assertFalse(LinkDownload.isYoutubeHost("youtube.com.example.org"))
        assertFalse(LinkDownload.isYoutubeHost("notyoutube.com"))
    }

    @Test
    fun `resolution sorting uses height not lexical order`() {
        assertEquals(1080, LinkDownload.resolutionHeight("1080p60"))
        assertTrue(LinkDownload.resolutionHeight("1080p") > LinkDownload.resolutionHeight("720p"))
        assertEquals(0, LinkDownload.resolutionHeight("unknown"))
    }
}
