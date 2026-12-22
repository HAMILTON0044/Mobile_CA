package com.daywell.app

import com.daywell.app.core.model.*
import com.daywell.app.core.network.RecordApi
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.data.repository.TodaySummary
import com.daywell.app.feature.goals.loadWeek
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Response

/** @author D */
class RecordRepositoryTest {
    private val day = LocalDate.of(2026, 6, 1)
    private val run = WellnessRecord(5, 1, RecordKind.EXERCISE, day.toString(), 30, "Running", null)

    private class Pages(vararg pages: RecordPage) : RecordApi {
        val queries = mutableListOf<List<Any?>>()
        private val results = pages.iterator()

        override suspend fun listRecords(
            from: String?, to: String?, kind: RecordKind?, limit: Int, cursor: String?,
        ): Response<RecordPage> {
            queries.add(listOf(from, to, kind, limit, cursor))
            return Response.success(results.next())
        }

        override suspend fun addRecord(request: CreateRecordRequest): Nothing = error("Unexpected write")
        override suspend fun editRecord(id: Long, request: UpdateRecordRequest): Nothing = error("Unexpected write")
        override suspend fun deleteRecord(id: Long, version: Int): Nothing = error("Unexpected write")
        override suspend fun getRecord(id: Long): Nothing = error("Unexpected detail request")
    }

    @Test fun todayCombinesPagesWithoutCountingDuplicatesOrOtherDays() = runBlocking {
        val sleep = run.copy(id = 4, kind = RecordKind.SLEEP, durationMin = 390, activity = null)
        val walk = run.copy(id = 3, durationMin = 45, activity = "Walking")
        val old = run.copy(id = 2, recordDay = day.minusDays(1).toString())
        val api = Pages(RecordPage(listOf(run, sleep), "next"), RecordPage(listOf(sleep, walk, old), null))

        assertEquals(TodaySummary(390, 75), RecordRepository(api).today(day))
        assertEquals(listOf(null, "next").map { listOf(day.toString(), day.toString(), null, 100, it) }, api.queries)
    }

    @Test fun mixedWeekTracksNightsWithoutAveragingInMissingDays() = runBlocking {
        val sleep = run.copy(id = 3, kind = RecordKind.SLEEP, durationMin = 390, activity = null)
        val prior = sleep.copy(id = 2, recordDay = day.minusDays(1).toString(), durationMin = 420)
        val old = sleep.copy(id = 1, recordDay = day.minusDays(7).toString())
        val api = Pages(RecordPage(listOf(run, sleep), "a"), RecordPage(listOf(sleep, prior, old), null))
        val week = loadWeek(api, day)
        assertEquals(7, week.sleep.size)
        assertEquals(2, week.nights)
        assertEquals(405, week.average)
        assertEquals(390, week.sleep[day])
        assertEquals(30, week.exercise[day])
        assertEquals(listOf("2026-05-26", "2026-06-01", null, 100, "a"), api.queries.last())
    }

    @Test fun exerciseAloneDoesNotCreateSleepData() = runBlocking {
        val week = loadWeek(Pages(RecordPage(listOf(run), null)), day)
        assertEquals(null, week.average)
        assertEquals(0, week.nights)
    }

    @Test fun missingSleepIsNotAZeroHourMeasurement() = runBlocking {
        val api = Pages(RecordPage(emptyList(), null))
        assertEquals(TodaySummary(null, 0), RecordRepository(api).today(day))
    }

    @Test fun recentHasItsOwnFiveRecordLimitAndNoDateFilter() = runBlocking {
        val rows = (8L downTo 1L).map { run.copy(id = it) }
        val api = Pages(RecordPage(rows, "next"))
        assertEquals(rows.take(5), RecordRepository(api).recent())
        assertEquals(listOf(null, null, null, 5, null), api.queries.single())
    }

    @Test fun historyForwardsBothDatesKindAndOpaqueCursor() = runBlocking {
        val api = Pages(RecordPage(listOf(run), null))
        RecordRepository(api).page(RecordFilter(RecordKind.EXERCISE, day.minusDays(6), day), "p+/=")
        assertEquals(listOf("2026-05-26", "2026-06-01", RecordKind.EXERCISE, 20, "p+/="), api.queries.single())
    }

    @Test(expected = IllegalArgumentException::class)
    fun reversedDatesAreRejected() {
        RecordFilter(from = day, to = day.minusDays(1))
    }

    @Test(expected = IllegalStateException::class)
    fun cursorCyclesCannotLoopForever() {
        val api = Pages(*listOf("a", "b", "a").map { RecordPage(emptyList(), it) }.toTypedArray())
        runBlocking { RecordRepository(api).today(day) }
    }
}
