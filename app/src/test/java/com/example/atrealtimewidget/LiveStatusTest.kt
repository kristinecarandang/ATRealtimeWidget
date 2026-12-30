package com.example.atrealtimewidget

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveStatusTest {
    @Test
    fun noLiveData_saysScheduled() {
        assertEquals("Scheduled (no live data)", describe(null))
    }

    @Test
    fun cancelled_saysCancelled() {
        assertEquals("Cancelled", describe(LiveStatus(cancelled = true, delaySeconds = null)))
    }

    @Test
    fun underOneMinuteLate_saysOnTime() {
        assertEquals("On time", describe(LiveStatus(cancelled = false, delaySeconds = 59)))
    }

    @Test
    fun exactlyOneMinuteLate_saysOneMinLate() {
        assertEquals("1 min late", describe(LiveStatus(cancelled = false, delaySeconds = 60)))
    }

    @Test
    fun twoAndABitMinutesLate_roundsDown() {
        assertEquals("2 min late", describe(LiveStatus(cancelled = false, delaySeconds = 125)))
    }

    @Test
    fun exactlyOneMinuteEarly_saysOneMinEarly() {
        assertEquals("1 min early", describe(LiveStatus(cancelled = false, delaySeconds = -60)))
    }

    private fun levelFor(delaySeconds: Int?, cancelled: Boolean = false) =
        statusLevel(LiveStatus(cancelled = cancelled, delaySeconds = delaySeconds))

    @Test
    fun level_noLiveData() {
        assertEquals(StatusLevel.NoLiveData, statusLevel(null))
        assertEquals(StatusLevel.NoLiveData, levelFor(delaySeconds = null))
    }

    @Test
    fun level_underOneMinuteEitherWay_isOnTime() {
        assertEquals(StatusLevel.OnTime, levelFor(delaySeconds = 59))
        assertEquals(StatusLevel.OnTime, levelFor(delaySeconds = -59))
    }

    @Test
    fun level_oneToFourMinutesLate_isMinor() {
        assertEquals(StatusLevel.Minor, levelFor(delaySeconds = 60))
        assertEquals(StatusLevel.Minor, levelFor(delaySeconds = 299))
    }

    @Test
    fun level_fiveMinutesLate_isMajor() {
        assertEquals(StatusLevel.Major, levelFor(delaySeconds = 300))
    }

    @Test
    fun level_early_isMinor() {
        assertEquals(StatusLevel.Minor, levelFor(delaySeconds = -60))
    }

    @Test
    fun level_cancelled_isMajorEvenWithNoDelay() {
        assertEquals(StatusLevel.Major, levelFor(delaySeconds = null, cancelled = true))
        assertEquals(StatusLevel.Major, levelFor(delaySeconds = 0, cancelled = true))
    }
}
