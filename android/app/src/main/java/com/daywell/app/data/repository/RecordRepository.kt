package com.daywell.app.data.repository

import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.RecordPage
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.network.apiError
import java.time.LocalDate
import retrofit2.HttpException

/** Both ends of the range are inclusive, in the record's calendar. @author D */
internal data class RecordFilter(
    val kind: RecordKind? = null,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
) {
    init { require(from == null || to == null || from <= to) }
}

/** Null sleep means no measurement, not zero hours. @author D */
internal data class TodaySummary(val sleepMin: Int?, val exerciseMin: Int)

/** Compatibility with older exercise-only servers during rollout. @author D */
internal class SleepNotAvailable : Exception()

/** Read-only access through the signed-in graph's RecordApi. @author D */
internal class RecordRepository(private val api: RecordApi) {
    suspend fun page(
        filter: RecordFilter,
        cursor: String? = null,
        limit: Int = 20,
    ): RecordPage {
        val response = api.listRecords(
            from = filter.from?.toString(), to = filter.to?.toString(),
            kind = filter.kind, limit = limit, cursor = cursor,
        )
        if (!response.isSuccessful) {
            if (filter.kind == RecordKind.SLEEP && response.code() == 400 &&
                response.apiError()?.code == "invalid_filter"
            ) throw SleepNotAvailable()
            throw HttpException(response)
        }
        val page = checkNotNull(response.body())
        check(page.nextCursor == null || (page.nextCursor.isNotBlank() && page.nextCursor != cursor))
        page.items.forEach {
            check(it.id > 0 && it.durationMin in 1..1440)
            LocalDate.parse(it.recordDay)
            checkNotNull(it.kind)
        }
        return page
    }

    suspend fun recent(): List<WellnessRecord> =
        page(RecordFilter(), limit = 5).items.distinctBy { it.id }.take(5)

    suspend fun today(day: LocalDate): TodaySummary {
        val filter = RecordFilter(from = day, to = day)
        val seenIds = mutableSetOf<Long>()
        val seenCursors = mutableSetOf<String>()
        var cursor: String? = null
        var sleep: Int? = null
        var exercise = 0
        do {
            val batch = page(filter, cursor, limit = 100)
            for (record in batch.items) {
                if (record.recordDay != day.toString() || !seenIds.add(record.id)) continue
                when (record.kind) {
                    RecordKind.SLEEP -> sleep = (sleep ?: 0) + record.durationMin
                    RecordKind.EXERCISE -> exercise += record.durationMin
                }
            }
            cursor = batch.nextCursor
            check(cursor == null || seenCursors.add(cursor))
        } while (cursor != null)
        return TodaySummary(sleep, exercise)
    }
}
