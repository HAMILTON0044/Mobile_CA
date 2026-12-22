package com.daywell.app

import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import com.daywell.app.feature.exercise.ExerciseForm
import com.daywell.app.feature.exercise.exerciseMinutes
import com.daywell.app.feature.exercise.projectedExerciseMinutes
import org.junit.Assert.*
import org.junit.Test

class ExerciseInputTest {
    /** @author D */
    @Test fun previewIncludesOtherWorkoutsButDoesNotDoubleCountAnEdit() {
        val day = recordToday()
        val original = WellnessRecord(1L, 1, RecordKind.EXERCISE, day.toString(), 30, "Running", null)
        assertEquals(75, projectedExerciseMinutes(day, 45, null, 30))
        assertEquals(75, projectedExerciseMinutes(day, 75, original, 30))
        assertEquals(90, projectedExerciseMinutes(day, 75, original, 45))
        assertEquals(60, projectedExerciseMinutes(day.minusDays(1), 15, original, 45))
        assertEquals(45, projectedExerciseMinutes(day, 45, null, null))
    }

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
