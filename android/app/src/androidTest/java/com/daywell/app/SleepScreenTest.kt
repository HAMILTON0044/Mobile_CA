package com.daywell.app

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.daywell.app.core.model.*
import com.daywell.app.core.network.RecordApi
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.sleep.SleepScreen
import com.daywell.app.navigation.LocalRecordApi
import com.daywell.app.ui.theme.DayWellTheme
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import retrofit2.Response

/** Exercise the real form without touching the user's account. @author D */
class SleepScreenTest {
    @get:Rule val ui = createComposeRule()
    private var saved: WellnessRecord? = null
    private val closed = AtomicBoolean(false)
    private val goals = object : GoalsApi {
        override suspend fun read() = Response.success(DailyGoals(480, null))
        override suspend fun update(goals: DailyGoals): Nothing = error("Unexpected goal write")
    }
    private val records = object : RecordApi {
        override suspend fun listRecords(from: String?, to: String?, kind: RecordKind?, limit: Int, cursor: String?) =
            Response.success(RecordPage(listOfNotNull(saved), null))

        override suspend fun addRecord(request: CreateRecordRequest): Response<WellnessRecord> {
            val record = WellnessRecord(1, 1, request.kind, request.recordDay, request.durationMin, request.activity, request.note)
            saved = record
            return Response.success(record)
        }

        override suspend fun getRecord(id: Long) = Response.success(requireNotNull(saved))

        override suspend fun editRecord(id: Long, request: UpdateRecordRequest): Response<WellnessRecord> {
            val record = requireNotNull(saved).copy(durationMin = request.durationMin, version = request.version + 1)
            saved = record
            return Response.success(record)
        }

        override suspend fun deleteRecord(id: Long, version: Int): Response<Unit> {
            saved = null
            return Response.success(Unit)
        }
    }

    private fun render() {
        val id = saved?.id
        ui.setContent {
            DayWellTheme {
                CompositionLocalProvider(LocalRecordApi provides records) {
                    SleepScreen(id, goals, { closed.set(true) }, {}, {})
                }
            }
        }
    }

    private fun click(label: String) = ui.onNodeWithText(label).performScrollTo().performClick()

    @Test fun enterHoursAndMinutesAndSave() {
        render()
        ui.onNodeWithText("Log sleep").assertIsDisplayed()
        ui.onNodeWithContentDescription("Back").assertHasClickAction()
        ui.onNodeWithText("History").assertHasClickAction()
        ui.onNodeWithText("Save sleep").assertIsNotEnabled()
        val inputs = ui.onAllNodes(hasSetTextAction())
        inputs[0].performTextInput("6")
        inputs[1].performTextInput("30")
        ui.onNodeWithText("6 h 30 min").assertExists()
        click("Save sleep")
        ui.waitUntil(5000) { closed.get() }
        assertEquals(390, saved?.durationMin)
    }

    @Test fun cancelDeletionThenEdit() {
        saved = WellnessRecord(1, 1, RecordKind.SLEEP, "2025-04-10", 390, null, null)
        render()
        click("Delete")
        ui.onNodeWithText("Cancel").performClick()
        assertNotNull(saved)
        click("Edit sleep")
        click("7 h")
        click("Save changes")
        ui.waitUntil(5000) { closed.get() }
        assertEquals(420, saved?.durationMin)
    }

    @Test fun deletionRequiresConfirmation() {
        saved = WellnessRecord(1, 1, RecordKind.SLEEP, "2025-04-10", 390, null, null)
        render()
        click("Delete")
        ui.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        ui.waitUntil(5000) { closed.get() }
        assertNull(saved)
    }
}
