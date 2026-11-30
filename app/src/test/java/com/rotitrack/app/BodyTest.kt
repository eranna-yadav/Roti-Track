package com.rotitrack.app

import com.rotitrack.app.data.Gender
import com.rotitrack.app.data.Measurement
import com.rotitrack.app.domain.Body
import com.rotitrack.app.domain.BodyPart
import com.rotitrack.app.domain.BodyRisk
import com.rotitrack.app.store.AppStore
import com.rotitrack.app.store.Storage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyTest {
    private class Mem : Storage {
        var text: String? = null
        override fun load() = text
        override fun save(text: String) { this.text = text }
        override fun clear() { text = null }
    }

    @Test fun mergeKeepsSameDayParts() {
        var log = Body.merge(emptyList(), Measurement("2026-11-01", waist = 90.0, hip = 100.0))
        log = Body.merge(log, Measurement("2026-11-01", chest = 95.0))
        assertEquals(1, log.size)
        assertEquals(Measurement("2026-11-01", waist = 90.0, hip = 100.0, chest = 95.0), log[0])
        log = Body.merge(log, Measurement("2026-11-08", waist = 88.5))
        assertEquals(listOf("2026-11-01", "2026-11-08"), log.map { it.day })
    }

    @Test fun emptyEntryIsNotSaved() {
        assertTrue(Body.merge(emptyList(), Measurement("2026-11-01")).isEmpty())
    }

    @Test fun progressAndLatest() {
        val log = listOf(
            Measurement("2026-11-01", waist = 90.0, hip = 100.0),
            Measurement("2026-11-08", hip = 99.0),
            Measurement("2026-11-15", waist = 87.5),
        )
        assertEquals(87.5, Body.latest(log, BodyPart.WAIST)!!, 0.0)
        assertEquals(99.0, Body.latest(log, BodyPart.HIP)!!, 0.0)
        val c = Body.change(log, BodyPart.WAIST)!!
        assertEquals(-2.5, c.change, 1e-9)
        assertEquals("2026-11-01", c.firstDay)
        assertNull(Body.change(log, BodyPart.CHEST))
    }

    @Test fun ratiosAndRisk() {
        assertEquals(BodyRisk.LOW, Body.waistToHipRisk(Body.waistToHip(75.0, 100.0), Gender.FEMALE))
        assertEquals(BodyRisk.MODERATE, Body.waistToHipRisk(0.82, Gender.FEMALE))
        assertEquals(BodyRisk.HIGH, Body.waistToHipRisk(0.86, Gender.FEMALE))
        assertEquals(BodyRisk.LOW, Body.waistToHipRisk(0.86, Gender.MALE))
        assertEquals(BodyRisk.HIGH, Body.waistToHipRisk(1.02, Gender.MALE))
        assertEquals(BodyRisk.LOW, Body.waistToHeightRisk(Body.waistToHeight(78.0, 160)))
        assertEquals(BodyRisk.MODERATE, Body.waistToHeightRisk(0.55))
        assertEquals(80, Body.waistLimit(Gender.FEMALE))
        assertEquals(90, Body.waistLimit(Gender.MALE))
        assertEquals(BodyRisk.LOW, Body.waistRisk(79.0, Gender.FEMALE))
        assertEquals(BodyRisk.MODERATE, Body.waistRisk(81.0, Gender.FEMALE))
        assertEquals(BodyRisk.HIGH, Body.waistRisk(99.0, Gender.MALE))
        assertFalse(Body.valid(5.0))
        assertTrue(Body.valid(82.5))
    }

    @Test fun storeSavesAndRemoves() {
        val mem = Mem()
        var changes = 0
        val store = AppStore(mem).also { it.onChange = { changes++ } }
        store.logMeasurement(Measurement("2026-11-01", waist = 90.0))
        assertEquals(1, AppStore(mem).state.measurements.size)
        assertTrue(changes > 0)
        store.removeMeasurement("2026-11-01")
        assertTrue(AppStore(mem).state.measurements.isEmpty())
    }
}
