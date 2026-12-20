package com.daywell.app.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import com.daywell.app.data.repository.RecordRepository
import com.daywell.app.data.repository.TodaySummary
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.profile.ProfileApi
import com.daywell.app.feature.profile.ProfileFields
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** @author D */
internal data class DashboardState(
    val date: LocalDate = recordToday(),
    val profile: ProfileFields? = null,
    val goals: DailyGoals? = null,
    val today: TodaySummary? = null,
    val recent: List<WellnessRecord>? = null,
    val loading: Boolean = true,
    val failed: Boolean = false,
)

/** A slow profile or goals request must not block the record cards. @author D */
internal class DashboardViewModel(
    private val records: RecordRepository,
    private val goals: GoalsApi,
    private val profile: ProfileApi,
) : ViewModel() {
    private val mutable = MutableStateFlow(DashboardState())
    val state = mutable.asStateFlow()
    private var refreshJob: Job? = null

    fun refresh() {
        refreshJob?.cancel()
        val day = recordToday()
        mutable.update { previous ->
            previous.copy(
                date = day, today = if (day == previous.date) previous.today else null,
                loading = true, failed = false,
            )
        }
        refreshJob = viewModelScope.launch {
            coroutineScope {
                launch { fetch({ records.today(day) }) { copy(today = it) } }
                launch { fetch({ records.recent() }) { copy(recent = it) } }
                launch { fetch({ checkNotNull(goals.read().body()) }) { copy(goals = it) } }
                launch { fetch({ checkNotNull(profile.read().body()).details }) { copy(profile = it) } }
            }
            mutable.update { it.copy(loading = false) }
        }
    }

    private suspend fun <T> fetch(request: suspend () -> T, transform: DashboardState.(T) -> DashboardState) {
        try {
            val result = request()
            currentCoroutineContext().ensureActive()
            mutable.update { it.transform(result) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            currentCoroutineContext().ensureActive()
            mutable.update { it.copy(failed = true) }
        }
    }
}
