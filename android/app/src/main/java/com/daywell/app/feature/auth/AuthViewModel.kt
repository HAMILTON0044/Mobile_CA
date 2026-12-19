package com.daywell.app.feature.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.daywell.app.BuildConfig
import com.daywell.app.R
import com.daywell.app.core.model.ApiError
import com.daywell.app.core.model.LoginRequest
import com.daywell.app.core.model.LoginResponse
import com.daywell.app.core.network.ApiClient
import com.daywell.app.core.network.SessionApis
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/** @author A */
internal sealed interface AuthState {
    data object Checking : AuthState
    data object RestoreFailed : AuthState
    data class Login(val message: Int? = null, val submitting: Boolean = false) : AuthState
    class Active(val apis: SessionApis) : AuthState
}

/** @author A */
internal fun LoginResponse.isUsable(now: Instant = Instant.now()): Boolean =
    !accessToken.isNullOrBlank() && runCatching { Instant.parse(expiresAt).isAfter(now) }.getOrDefault(false)

/** @author A */
internal class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SessionStore(app, BuildConfig.API_BASE_URL)
    private val client = BuildConfig.API_BASE_URL.takeIf { it.isNotBlank() }?.let(::ApiClient)
    private val current = MutableStateFlow<AuthState>(AuthState.Checking)
    val state = current.asStateFlow()
    private var expiry: Job? = null

    init { restore() }

    fun restore() {
        if (client == null) {
            current.value = AuthState.Login(R.string.auth_no_server)
            return
        }
        current.value = AuthState.Checking
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching { store.read() }.getOrElse { store.clear(); null }
            }
            if (saved == null) {
                current.value = AuthState.Login()
                return@launch
            }
            if (!saved.isUsable()) {
                clearSession(R.string.auth_expired)
                return@launch
            }
            val apis = session(saved)
            val response = attempt { apis.auth.checkSession() }
            when {
                response?.isSuccessful == true -> activate(saved, apis)
                response?.code() == 401 -> clearSession(R.string.auth_expired)
                else -> current.value = AuthState.RestoreFailed
            }
        }
    }

    fun login(email: String, password: String, register: Boolean) {
        val form = current.value as? AuthState.Login ?: return
        if (form.submitting || client == null) return
        current.value = AuthState.Login(submitting = true)
        viewModelScope.launch {
            val request = LoginRequest(email.trim(), password)
            val response = attempt {
                if (register) client.loginApi.register(request) else client.loginApi.login(request)
            }
            val body = response?.body()
            if (response?.isSuccessful != true || body == null || !body.isUsable()) {
                val code = response?.errorBody()?.use { error ->
                    attempt { Gson().fromJson(error.charStream(), ApiError::class.java)?.code }
                }
                val message = when {
                    code == "unknown_email" -> R.string.auth_unknown
                    code == "wrong_password" -> R.string.auth_wrong
                    code == "invalid_email" -> R.string.auth_email_format
                    code == "invalid_password" -> R.string.auth_password_check
                    response?.code() == 401 -> R.string.auth_credentials
                    response?.code() == 409 -> R.string.auth_taken
                    response?.code() == 429 -> R.string.auth_rate
                    response == null -> R.string.auth_network
                    else -> R.string.auth_service
                }
                current.value = AuthState.Login(message)
                return@launch
            }
            val saved = attempt { withContext(Dispatchers.IO) { store.save(body) } }
            if (saved == null) {
                attempt { session(body).auth.logout() }
                current.value = AuthState.Login(R.string.auth_storage)
            } else {
                activate(body)
            }
        }
    }

    private fun session(login: LoginResponse): SessionApis {
        lateinit var apis: SessionApis
        apis = checkNotNull(client).signedIn(login.accessToken) {
            viewModelScope.launch {
                if ((current.value as? AuthState.Active)?.apis === apis) {
                    expiry?.cancel()
                    clearSession(R.string.auth_expired)
                }
            }
        }
        return apis
    }

    private fun activate(login: LoginResponse, apis: SessionApis = session(login)) {
        val active = AuthState.Active(apis)
        current.value = active
        expiry = viewModelScope.launch {
            delay(Instant.parse(login.expiresAt).toEpochMilli() - System.currentTimeMillis())
            if (current.value === active) clearSession(R.string.auth_expired)
        }
    }

    fun logout() {
        val state = current.value
        if (state !is AuthState.Active && state != AuthState.RestoreFailed) return
        expiry?.cancel()
        current.value = AuthState.Checking
        viewModelScope.launch {
            val apis = (state as? AuthState.Active)?.apis ?: withContext(Dispatchers.IO) {
                runCatching { store.read() }.getOrNull()?.let { session(it) }
            }
            withContext(NonCancellable + Dispatchers.IO) { store.clear() }
            val response = attempt { apis?.auth?.logout() }
            val revoked = response?.isSuccessful == true || response?.code() == 401
            current.value = AuthState.Login(if (revoked) null else R.string.auth_local_logout)
        }
    }

    private suspend fun clearSession(message: Int) {
        current.value = AuthState.Checking
        withContext(NonCancellable + Dispatchers.IO) { store.clear() }
        current.value = AuthState.Login(message)
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }
}
