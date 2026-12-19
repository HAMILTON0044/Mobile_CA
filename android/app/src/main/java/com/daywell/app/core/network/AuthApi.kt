package com.daywell.app.core.network

import com.daywell.app.core.model.LoginRequest
import com.daywell.app.core.model.LoginResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Base URL ends in /api/v1/. The shared HTTP client supplies the bearer token
 * for logout and record requests, but skips login.
 * @author D, A
 */
interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("auth/me")
    suspend fun checkSession(): Response<Unit>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>
}
