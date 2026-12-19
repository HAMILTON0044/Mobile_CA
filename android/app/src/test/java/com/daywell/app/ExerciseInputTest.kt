package com.daywell.app

import com.daywell.app.core.recordToday
import com.daywell.app.feature.exercise.ExerciseForm
import com.daywell.app.feature.exercise.exerciseMinutes
import org.junit.Assert.*
import org.junit.Test

class ExerciseInputTest {
    @Test fun durationBoundaries() {
        assertEquals(90, exerciseMinutes("1", "30"))
        assertEquals(1440, exerciseMinutes("24", ""))
        assertEquals(1, exerciseMinutes("", "1"))
        assertNull(exerciseMinutes("1", "60"))
        assertNull(exerciseMinutes("24", "1"))
        assertNull(exerciseMinutes("0", "0"))
    }

    @Test fun onlyCompletedExerciseCanBeLogged() {
        val form = ExerciseForm(activity = "Running", minutes = "30")
        assertTrue(form.valid)
        assertFalse(form.copy(day = recordToday().plusDays(1)).valid)
        assertFalse(form.copy(activity = " ").valid)
        assertFalse(form.copy(minutes = "1441").valid)
    }
}
