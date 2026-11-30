package com.rotitrack.app.domain

import com.rotitrack.app.data.AppState

/**
 * The 30-day challenge: a day counts when you log at least two meals, reach your water goal
 * and move (20 minutes of exercise, or your step goal). Missed days don't reset anything;
 * the challenge is done after 30 such days.
 */
object Challenge30 {
    const val DAYS = 30
    const val MEAL_SLOTS = 2
    const val MOVE_MINUTES = 20

    data class Tasks(val meals: Boolean, val water: Boolean, val move: Boolean) {
        val done: Boolean get() = meals && water && move
        val count: Int get() = listOf(meals, water, move).count { it }
    }

    fun tasks(mealSlots: Int, waterMl: Int, waterGoalMl: Int, exerciseMinutes: Int, steps: Int, stepGoal: Int) = Tasks(
        meals = mealSlots >= MEAL_SLOTS,
        water = waterGoalMl > 0 && waterMl >= waterGoalMl,
        move = exerciseMinutes >= MOVE_MINUTES || (stepGoal > 0 && steps >= stepGoal),
    )

    fun tasksFor(s: AppState, day: String, waterTotal: (String) -> Int, steps: Int = s.steps[day] ?: 0): Tasks = tasks(
        mealSlots = s.meals.filter { it.day == day }.map { it.slot }.distinct().size,
        waterMl = waterTotal(day),
        waterGoalMl = s.profile.waterGoalMl,
        exerciseMinutes = s.exercises.filter { it.day == day }.sumOf { it.minutes },
        steps = steps,
        stepGoal = s.prefs.stepGoal,
    )

    /** Completed days from the start until [today], at most 30. [tasksFor] gives each day's tasks. */
    fun doneDays(start: String?, today: String, tasksFor: (String) -> Tasks): List<String> {
        if (start == null || start > today) return emptyList()
        val out = mutableListOf<String>()
        var d: String = start
        while (d <= today && out.size < DAYS) {
            if (tasksFor(d).done) out += d
            d = Days.shift(d, 1)
        }
        return out
    }
}
