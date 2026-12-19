package com.daywell.app.feature.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.core.model.ApiError
import com.daywell.app.core.model.CreateRecordRequest
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.network.RecordApi
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.Response

/** @author C */
internal enum class Problem { INVALID, SESSION, MISSING, CONFLICT, RETRY, NETWORK }

/** @author C */
internal data class ExerciseState(
    val form: ExerciseForm = ExerciseForm(),
    val record: WellnessRecord? = null,
    val editing: Boolean = true,
    val validate: Boolean = false,
    val busy: Boolean = false,
    val problem: Problem? = null,
    val detail: String? = null,
    val saved: Boolean = false,
)

/** @author C. One ViewModel per navigation entry. */
internal class ExerciseViewModel(private val api: RecordApi, private val id: Long?) : ViewModel() {
    private val mutable = MutableStateFlow(ExerciseState(editing = id == null))
    val state = mutable.asStateFlow()
    private var pending: CreateRecordRequest? = null
    private val initialForm = mutable.value.form

    fun hasChanges(): Boolean {
        val current = mutable.value
        return current.editing && current.form != (current.record?.let { ExerciseForm(it) } ?: initialForm)
    }

    init {
        if (id != null) load()
    }

    fun load() {
        if (id == null) return
        request {
            val response = api.getRecord(id)
            if (!response.isSuccessful) return@request failure(response)
            val record = requireNotNull(response.body())
            if (record.kind != RecordKind.EXERCISE || record.id != id) {
                mutable.value = mutable.value.copy(problem = Problem.MISSING)
                return@request
            }
            mutable.value = ExerciseState(ExerciseForm(record), record, editing = false)
        }
    }

    fun change(form: ExerciseForm) {
        val current = mutable.value
        if (current.busy || current.form == form) return
        pending = null
        mutable.value = current.copy(form = form,
            problem = current.problem?.takeUnless { it == Problem.INVALID }, detail = null)
    }

    fun edit() {
        mutable.value = mutable.value.copy(editing = true)
    }

    fun cancelEdit() {
        val record = mutable.value.record ?: return
        mutable.value = ExerciseState(ExerciseForm(record), record, editing = false)
    }

    fun save() {
        val current = mutable.value
        val form = current.form
        if (!form.valid) {
            mutable.value = current.copy(validate = true)
            return
        }
        request {
            val response = if (id == null) {
                // A lost response must not turn the next Save into another insert.
                val body = pending ?: form.create().also { pending = it }
                api.addRecord(body)
            } else {
                api.editRecord(id, form.update(requireNotNull(current.record).version))
            }
            if (!response.isSuccessful) return@request failure(response)
            val record = requireNotNull(response.body())
            check(record.kind == RecordKind.EXERCISE && record.id > 0 && record.version > 0)
            mutable.value = current.copy(record = record, saved = true)
        }
    }

    fun delete() {
        val record = mutable.value.record ?: return
        request {
            val response = api.deleteRecord(record.id, record.version)
            if (!response.isSuccessful) return@request failure(response)
            mutable.value = mutable.value.copy(saved = true)
        }
    }

    private fun request(block: suspend () -> Unit) {
        if (mutable.value.busy || mutable.value.saved) return
        mutable.value = mutable.value.copy(busy = true, problem = null, detail = null)
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutable.value = mutable.value.copy(problem = Problem.NETWORK)
            } finally {
                mutable.value = mutable.value.copy(busy = false)
            }
        }
    }

    private fun failure(response: Response<*>) {
        val error = runCatching {
            Gson().fromJson(response.errorBody()?.string(), ApiError::class.java)
        }.getOrNull()
        val problem = when (response.code()) {
            400 -> Problem.INVALID
            401 -> Problem.SESSION
            404 -> Problem.MISSING
            409 -> Problem.CONFLICT
            429, 503 -> Problem.RETRY
            else -> Problem.NETWORK
        }
        mutable.value = mutable.value.copy(problem = problem,
            detail = error?.detail?.takeIf { problem == Problem.INVALID || problem == Problem.CONFLICT })
    }
}
