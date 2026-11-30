package com.rotitrack.app

import com.rotitrack.app.domain.Sleep
import org.junit.Assert.assertEquals
import org.junit.Test

class SleepCalculatorTest {
    private fun hm(o: Sleep.Option) = "%d:%02d".format(o.hour, o.minute)

    @Test fun bedtimesForSevenThirty() {
        // Same as the well-known calculators: 7:30 AM → 10:15 PM, 11:45 PM, 1:15 AM.
        val b = Sleep.bedtimes(7 * 60 + 30)
        assertEquals(listOf("22:15", "23:45", "1:15"), b.map(::hm))
        assertEquals(listOf(6, 5, 4), b.map { it.cycles })
    }

    @Test fun wakeTimesFromElevenPm() {
        val w = Sleep.wakeTimes(23 * 60)
        assertEquals(listOf("5:15", "6:45", "8:15"), w.map(::hm))
        assertEquals(listOf(360, 450, 540), w.map { it.sleepMinutes })
    }

    @Test fun bestFollowsTheGoal() {
        val b = Sleep.bedtimes(6 * 60 + 30)
        assertEquals(5, Sleep.best(b, 480)!!.cycles) // 8 h goal → 7½ h
        assertEquals(6, Sleep.best(b, 540)!!.cycles)
        assertEquals(6, Sleep.best(b, 495)!!.cycles) // tie between 7½ and 9 h → longer
        assertEquals(4, Sleep.best(b, 360)!!.cycles)
    }
}
