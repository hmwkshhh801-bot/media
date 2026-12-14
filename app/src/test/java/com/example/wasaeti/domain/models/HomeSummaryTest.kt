package com.example.wasaeti.domain.models

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeSummaryTest {

    @Test
    fun `empty summary reports zero of everything`() {
        val summary = HomeSummary.Empty

        assertEquals(0, summary.videoCount)
        assertEquals(0, summary.photoCount)
        assertEquals(0, summary.audioCount)
        assertEquals(0, summary.totalCount)
    }

    @Test
    fun `total counts only public media, never vault items`() {
        val summary = HomeSummary(
            videoCount = 4,
            photoCount = 10,
            audioCount = 6,
            vaultCount = 99,
        )

        assertEquals(20, summary.totalCount)
    }
}
