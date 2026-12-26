package com.daywell.app.core.network

import com.daywell.app.core.model.ApiError
import com.daywell.app.feature.chat.ChatApi
import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.profile.ProfileApi
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

private val errorJson = Gson()

/** Consume the error body once. Callers still fall back to the HTTP status for non-JSON responses. */
internal fun Response<*>.apiError(): ApiError? = try {
    errorBody()?.use { errorJson.fromJson(it.charStream(), ApiError::class.java) }
} catch (e: CancellationException) {
    throw e
} catch (_: Exception) {
    null
}

/** @author A */
internal class ApiClient(baseUrl: String) {
    private val http = OkHttpClient.Builder()
        .followRedirects(false)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()
    private val retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val loginApi: AuthApi = retrofit.create(AuthApi::class.java)

    // Each signed-in graph owns its client. A delayed request never gets a newer account's JWT.
    fun signedIn(token: String, onUnauthorized: () -> Unit): SessionApis {
        val loginUrl = retrofit.baseUrl().resolve("auth/login")
        val registerUrl = retrofit.baseUrl().resolve("auth/register")
        val client = http.newBuilder().addInterceptor { chain ->
            val request = chain.request()
            val url = request.url
            val base = retrofit.baseUrl()
            if (url == loginUrl || url == registerUrl || url.host != base.host || url.port != base.port ||
                url.scheme != base.scheme || !url.encodedPath.startsWith(base.encodedPath)
            ) return@addInterceptor chain.proceed(request)

            val signed = request.newBuilder().header("Authorization", "Bearer $token").build()
            chain.proceed(signed).also { if (it.code == 401) onUnauthorized() }
        }.build()
        val api = retrofit.newBuilder().client(client).build()
        // Profile and goal replacements use explicit nulls to clear fields.
        // Keep the existing record API's JSON contract unchanged.
        val account = Retrofit.Builder().baseUrl(api.baseUrl()).client(client)
            .addConverterFactory(GsonConverterFactory.create(GsonBuilder().serializeNulls().create()))
            .build()
        val chat = api.newBuilder().client(client.newBuilder()
            .callTimeout(50, TimeUnit.SECONDS).readTimeout(45, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false).build()).build()
        return SessionApis(
            api.create(AuthApi::class.java), api.create(RecordApi::class.java),
            account.create(ProfileApi::class.java), account.create(GoalsApi::class.java),
            chat.create(ChatApi::class.java),
        )
    }
}

/** @author A */
internal class SessionApis(
    val auth: AuthApi,
    val records: RecordApi,
    val profile: ProfileApi,
    val goals: GoalsApi,
    val chat: ChatApi,
)
