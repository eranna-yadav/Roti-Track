package com.rotitrack.app

import com.rotitrack.app.data.AppState
import com.rotitrack.app.data.ACTIVITIES
import com.rotitrack.app.data.MealSlot
import com.rotitrack.app.data.builtinFood
import com.rotitrack.app.domain.Challenge30
import com.rotitrack.app.domain.Days
import com.rotitrack.app.store.AppStore
import com.rotitrack.app.store.Storage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeTest {
    private class Mem : Storage {
        var text: String? = null
        override fun load() = text
        override fun save(text: String) { this.text = text }
        override fun clear() { text = null }
    }

    @Test fun taskRules() {
        assertTrue(Challenge30.tasks(2, 2000, 2000, 20, 0, 8000).done)
        assertTrue(Challenge30.tasks(3, 2500, 2000, 0, 8000, 8000).done)
        assertFalse(Challenge30.tasks(1, 2500, 2000, 30, 0, 8000).done)
        assertFalse(Challenge30.tasks(2, 1999, 2000, 30, 0, 8000).done)
        assertFalse(Challenge30.tasks(2, 2000, 2000, 19, 7999, 8000).done)
        assertEquals(2, Challenge30.tasks(2, 2000, 2000, 0, 0, 8000).count)
    }

    @Test fun missedDaysDontCountAndStopAtThirty() {
        val start = "2026-01-01"
        val done = Challenge30.doneDays(start, "2026-03-31") { d -> Challenge30.Tasks(true, true, d.last().digitToInt() % 2 == 0) }
        assertEquals(30, done.size)
        assertTrue(done.all { it.last().digitToInt() % 2 == 0 })
        assertTrue(Challenge30.doneDays(null, "2026-03-31") { Challenge30.Tasks(true, true, true) }.isEmpty())
    }

    @Test fun storeTracksToday() {
        val store = AppStore(Mem())
        val today = Days.today()
        store.startChallenge()
        assertEquals(0, store.challengeDays().size)
        store.logFood(builtinFood("roti")!!, 2.0, MealSlot.LUNCH, today)
        store.logFood(builtinFood("dal-tadka")!!, 1.0, MealSlot.DINNER, today)
        store.addWater(store.profile.waterGoalMl)
        assertFalse(store.challengeTasks().done)
        store.addExercise(ACTIVITIES.first(), 25, today)
        assertTrue(store.challengeTasks().done)
        assertEquals(listOf(today), store.challengeDays())
        store.endChallenge()
        assertEquals(null, store.state.challenge.startDay)
        assertEquals(0, store.state.challenge.completed)
    }
}
