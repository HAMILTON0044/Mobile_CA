package com.daywell.app.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.R
import com.daywell.app.feature.goals.DailyGoals
import com.daywell.app.feature.goals.GoalsApi
import com.google.gson.JsonParseException
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException

/** @author A */
internal enum class ProfilePanel { Overview, Details, Goals, OtherSessions }

/** Scoped to the profile back stack entry and its signed-in client. @author A */
internal class ProfileViewModel(
    private val profileApi: ProfileApi,
    private val goalsApi: GoalsApi,
) : ViewModel() {
    var profile by mutableStateOf<Profile?>(null)
        private set
    var goals by mutableStateOf<DailyGoals?>(null)
        private set
    var panel by mutableStateOf(ProfilePanel.Overview)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<Int?>(null)
        private set

    init { reload() }

    fun open(next: ProfilePanel) {
        if (busy) return
        error = null
        panel = next
    }

    fun reload() = request {
        profile = profileApi.read().body()
        goals = goalsApi.read().body()
        if (profile == null || goals == null) error = R.string.profile_load_failed
    }

    fun save(fields: ProfileFields) = save({ profileApi.update(fields) }) {
        profile = profile?.copy(details = fields)
    }

    fun saveGoals(value: DailyGoals) = save({ goalsApi.update(value) }) {
        goals = value
    }

    fun signOutOthers() = save({ profileApi.signOutOthers() }) {
        profile = profile?.copy(otherSessions = 0)
    }

    private fun save(send: suspend () -> Response<Unit>, apply: () -> Unit) = request {
        val result = send()
        if (result.isSuccessful) {
            apply()
            panel = ProfilePanel.Overview
        } else {
            error = if (result.code() == 400) R.string.profile_invalid else R.string.profile_save_failed
        }
    }

    private fun request(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                block()
            } catch (_: IOException) {
                error = R.string.profile_network
            } catch (_: JsonParseException) {
                error = R.string.profile_network
            } finally {
                busy = false
            }
        }
    }
}
