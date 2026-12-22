package com.daywell.app

import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import com.daywell.app.feature.sleep.SleepForm
import org.junit.Assert.*
import org.junit.Test

/** @author D */
class SleepFormTest {
    @Test fun onlyWholeDurationsFromOneMinuteThroughOneDayAreValid() {
        assertFalse(SleepForm().valid)
        assertTrue(SleepForm(minutes = "1").valid)
        assertTrue(SleepForm(hours = "24", minutes = "0").valid)
        for ((hours, minutes) in listOf("0" to "0", "-1" to "30", "24" to "1", "1" to "60", "7.5" to "")) {
            assertFalse(SleepForm(hours = hours, minutes = minutes).valid)
        }
    }

    @Test fun validatesWakeDayAndCountsUnicodeNotes() {
        val form = SleepForm(hours = "7", note = "🌙".repeat(300))
        assertTrue(form.valid)
        assertFalse(form.copy(note = form.note + "a").valid)
        assertFalse(form.copy(day = recordToday().plusDays(1)).valid)
    }

    @Test fun createsSleepWithoutAnActivityAndUsesANewIdForIndependentSaves() {
        val day = recordToday().minusDays(1)
        val form = SleepForm(day, "6", "30", "  ")
        val request = form.create()
        assertEquals(RecordKind.SLEEP, request.kind)
        assertEquals(day.toString(), request.recordDay)
        assertEquals(390, request.durationMin)
        assertNull(request.note)
        assertNull(request.activity)
        assertNotEquals(request.requestId, form.create().requestId)
    }

    @Test fun editPreservesTheVersionAndWakeDate() {
        val original = WellnessRecord(17L, 3, RecordKind.SLEEP, "2025-11-30", 390, null, "Rested")
        val form = SleepForm(original)
        assertEquals("6", form.hours)
        assertEquals("30", form.minutes)
        val edit = form.copy(hours = "7", minutes = "0").update(original.version)
        assertEquals(420, edit.durationMin)
        assertEquals(3, edit.version)
        assertEquals(original.recordDay, edit.recordDay)
        assertEquals("Rested", edit.note)
        assertEquals(RecordKind.SLEEP, edit.kind)
        assertNull(edit.activity)
    }
}
