package com.daywell.app.feature.goals

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.R
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.recordToday
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

internal class GoalsViewModel(private val api: GoalsApi, private val records: RecordApi) : ViewModel() {
    var goals by mutableStateOf<DailyGoals?>(null)
        private set
    var week by mutableStateOf<Map<LocalDate, Int>?>(null)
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
        if (weekJob?.isActive == true) return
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

internal suspend fun loadWeek(api: RecordApi, today: LocalDate): Map<LocalDate, Int> {
    val first = today.minusDays(6)
    val totals = (0L..6L).associateBy({ first.plusDays(it) }, { 0 }).toMutableMap()
    val seen = mutableSetOf<String>()
    var cursor: String? = null
    do {
        val page = checkNotNull(api.listRecords(first.toString(), today.toString(),
            RecordKind.EXERCISE, 100, cursor).body())
        for (item in page.items) {
            val day = LocalDate.parse(item.recordDay)
            if (item.kind == RecordKind.EXERCISE && day in totals) {
                totals[day] = totals.getValue(day) + item.durationMin
            }
        }
        cursor = page.nextCursor
        check(cursor == null || seen.add(cursor))
    } while (cursor != null)
    return totals
}
