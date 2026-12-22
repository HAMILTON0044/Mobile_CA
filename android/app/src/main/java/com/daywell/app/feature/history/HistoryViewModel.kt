package com.daywell.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.data.repository.RecordFilter
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.data.repository.SleepNotAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** @author D */
internal enum class HistoryFailure { REFRESH, MORE, SLEEP_PENDING }

/** @author D */
internal data class HistoryState(
    val filter: RecordFilter = RecordFilter(),
    val items: List<WellnessRecord> = emptyList(),
    val nextCursor: String? = null,
    val loading: Boolean = true,
    val appending: Boolean = false,
    val failure: HistoryFailure? = null,
)

/** One ViewModel per history tab. A new filter invalidates all previous cursors. @author D */
internal class HistoryViewModel(
    private val records: RecordRepository, initialFilter: RecordFilter = RecordFilter(),
) : ViewModel() {
    private val mutable = MutableStateFlow(HistoryState(filter = initialFilter))
    val state = mutable.asStateFlow()
    private var job: Job? = null
    private val usedCursors = mutableSetOf<String>()

    fun filter(filter: RecordFilter) {
        if (filter != mutable.value.filter) load(filter, null)
    }

    fun refresh() = load(mutable.value.filter, null)

    fun more() {
        val state = mutable.value
        if (state.loading || state.appending) return
        load(state.filter, state.nextCursor ?: return)
    }

    private fun load(filter: RecordFilter, cursor: String?) {
        job?.cancel()
        val previous = mutable.value
        val append = cursor != null
        if (!append) usedCursors.clear()
        val sameFilter = previous.filter == filter
        val pending = HistoryState(
            filter = filter, items = if (sameFilter) previous.items else emptyList(),
            nextCursor = if (append) cursor else null, loading = !append, appending = append,
        )
        mutable.value = pending
        job = viewModelScope.launch {
            try {
                val page = records.page(filter, cursor)
                ensureActive()
                check(page.nextCursor !in usedCursors)
                if (cursor != null) usedCursors.add(cursor)
                val rows = if (append) previous.items + page.items else page.items
                mutable.value = HistoryState(
                    filter, rows.distinctBy { it.id }, page.nextCursor, loading = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: SleepNotAvailable) {
                ensureActive()
                mutable.value = HistoryState(filter, loading = false, failure = HistoryFailure.SLEEP_PENDING)
            } catch (_: Exception) {
                ensureActive()
                mutable.value = pending.copy(
                    loading = false, appending = false,
                    failure = if (append) HistoryFailure.MORE else HistoryFailure.REFRESH,
                )
            }
        }
    }
}
