package com.daywell.app.feature.goals

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.recordToday
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.data.repository.RecordRepository
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

/** @author A, D */
internal class GoalsViewModel(private val api: GoalsApi, private val records: RecordApi) : ViewModel() {
    var goals by mutableStateOf<DailyGoals?>(null)
        private set
    var week by mutableStateOf<RecordWeek?>(null)
        private set
    var editing by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    var weekFailed by mutableStateOf(false)
        private set
    private var weekJob: Job? = null

    fun edit(value: Boolean) {
        if (busy) return
        editing = value
        error = null
    }

    fun refresh() {
        if (busy || editing) return
        weekFailed = false
        request(R.string.goals_load_error) {
            goals = checkNotNull(api.read().body())
        }
        // A failed activity query should not block editing daily targets.
        weekJob?.cancel()
        weekJob = viewModelScope.launch {
            try {
                week = loadWeek(records, recordToday())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                week = null
                weekFailed = true
            }
        }
    }

    fun save(value: DailyGoals) = request(R.string.profile_network) {
        if (api.update(value).isSuccessful) {
            goals = value
            editing = false
        } else {
            error = R.string.profile_save_failed
        }
    }

    private fun request(failure: Int, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = failure
            } finally {
                busy = false
            }
        }
    }
}

/** Missing nights do not lower the average. @author D */
internal data class RecordWeek(
    val sleep: Map<LocalDate, Int>, val exercise: Map<LocalDate, Int>,
) {
    val nights = sleep.values.count { it > 0 }
    val average = if (nights == 0) null else (sleep.values.sum().toDouble() / nights).roundToInt()
}

/** @author A, D */
internal suspend fun loadWeek(api: RecordApi, today: LocalDate): RecordWeek {
    val first = today.minusDays(6)
    val days = (0L..6L).associateBy({ first.plusDays(it) }, { 0 })
    val sleep = days.toMutableMap()
    val exercise = days.toMutableMap()
    val records = RecordRepository(api)
    val filter = RecordFilter(from = first, to = today)
    val seen = mutableSetOf<String>()
    val ids = mutableSetOf<Long>()
    var cursor: String? = null
    do {
        val page = records.page(filter, cursor, limit = 100)
        for (item in page.items) {
            val day = LocalDate.parse(item.recordDay)
            if (day !in days || !ids.add(item.id)) continue
            val totals = if (item.kind == RecordKind.SLEEP) sleep else exercise
            totals[day] = totals.getValue(day) + item.durationMin
        }
        cursor = page.nextCursor
        check(cursor == null || seen.add(cursor))
    } while (cursor != null)
    return RecordWeek(sleep, exercise)
}
