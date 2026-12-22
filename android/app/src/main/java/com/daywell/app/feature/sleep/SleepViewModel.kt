package com.daywell.app.feature.sleep

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.R
import com.daywell.app.core.model.CreateRecordRequest
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.daywell.app.core.network.apiError
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.Response

/** @author D */
internal class SleepViewModel(
    private val api: RecordApi,
    private val goalsApi: GoalsApi,
    private val id: Long?,
) : ViewModel() {
    var record by mutableStateOf<WellnessRecord?>(null)
        private set
    var form by mutableStateOf(SleepForm())
        private set
    var editing by mutableStateOf(id == null)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set
    var finished by mutableStateOf(false)
        private set
    var goals by mutableStateOf<DailyGoals?>(null)
        private set
    var goalError by mutableStateOf(false)
        private set

    private var original = form
    private var pending: CreateRecordRequest? = null
    private var goalJob: Job? = null
    val dirty get() = editing && form != original

    init { if (id != null) load() }

    fun refreshGoal() {
        goalJob?.cancel()
        goalError = false
        goalJob = viewModelScope.launch {
            try {
                goals = checkNotNull(goalsApi.read().body())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                goalError = true
            }
        }
    }

    fun load() {
        val key = id ?: return
        request {
            val response = api.getRecord(key)
            if (!response.isSuccessful) return@request fail(response)
            val value = checkNotNull(response.body())
            check(value.kind == RecordKind.SLEEP && value.id == key && value.durationMin in 1..1440)
            original = SleepForm(value)
            form = original
            record = value
            editing = false
        }
    }

    fun edit(enable: Boolean) {
        if (busy || record == null) return
        editing = enable
        form = original
        error = null
    }

    fun change(value: SleepForm) {
        if (!editing || busy || form == value) return
        if (error == R.string.ex_conflict || error == R.string.sl_missing) return
        form = value
        pending = null
        error = null
    }

    fun save() {
        if (!form.valid || !editing) return
        request {
            val response = if (id == null) {
                // A timeout may follow a successful insert. Retry with the original UUID.
                val body = pending ?: form.create().also { pending = it }
                api.addRecord(body)
            } else {
                api.editRecord(id, form.update(requireNotNull(record).version))
            }
            if (!response.isSuccessful) return@request fail(response)
            val saved = checkNotNull(response.body())
            check(saved.kind == RecordKind.SLEEP && saved.id > 0 && (id == null || saved.id == id))
            finished = true
        }
    }

    fun delete() {
        val current = record ?: return
        request {
            val response = api.deleteRecord(current.id, current.version)
            if (response.isSuccessful) finished = true else fail(response)
        }
    }

    private fun fail(response: Response<*>) {
        error = when (response.code()) {
            400 -> R.string.ex_invalid
            401 -> R.string.ex_session
            404 -> R.string.sl_missing
            409 -> when (response.apiError()?.code) {
                "duplicate_sleep" -> R.string.sl_duplicate
                "request_deleted" -> R.string.sl_missing
                else -> if (id != null) R.string.ex_conflict else R.string.sl_request_conflict
            }
            429, 503 -> R.string.ex_later
            else -> R.string.ex_network
        }
    }

    private fun request(action: suspend () -> Unit) {
        if (busy || finished) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error = R.string.ex_network
            } finally {
                busy = false
            }
        }
    }
}
