package com.zarvinx.keep_track.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "en")
class UpcomingStatusTest {
    private val resources get() = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun premiereUsesSeasonNumberAndCountdown() {
        fun premiere(days: Long) = upcomingStatusText(resources, 5, 1, TimeUnit.DAYS.toMillis(days) + 1)
        assertEquals("Season 5 starts today", premiere(0))
        assertEquals("Season 5 starts tomorrow", premiere(1))
        assertEquals("Season 5 starts in 3 days", premiere(3))
        assertEquals("Season 5 starts in 1 week", premiere(7))
        assertEquals("Season 5 starts in 4 months", premiere(125))
    }

    @Test
    fun laterEpisodesAndSpecialsKeepEpisodeCopy() {
        val month = TimeUnit.DAYS.toMillis(30)
        assertEquals("Next episode airs in 1 month", upcomingStatusText(resources, 5, 2, month))
        assertEquals("Next episode airs in 1 month", upcomingStatusText(resources, 0, 1, month))
        assertEquals("Next episode airs in 1 month", upcomingStatusText(resources, null, 1, month))
        assertNull(upcomingStatusText(resources, 5, 1, 0))
    }
}
