package com.daywell.app.core.network

import com.daywell.app.feature.goals.GoalsApi
import com.daywell.app.feature.profile.ProfileApi
import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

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
        return SessionApis(
            api.create(AuthApi::class.java), api.create(RecordApi::class.java),
            account.create(ProfileApi::class.java), account.create(GoalsApi::class.java),
        )
    }
}

/** @author A */
internal class SessionApis(
    val auth: AuthApi,
    val records: RecordApi,
    val profile: ProfileApi,
    val goals: GoalsApi,
)
