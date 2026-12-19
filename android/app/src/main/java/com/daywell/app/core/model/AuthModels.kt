package com.daywell.app.core.model

import com.google.gson.annotations.SerializedName

/**
 * A regular class keeps the password out of the generated data-class toString().
 * @author D
 */
class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

/**
 * expiresAt is the server's ISO 8601 timestamp, including its UTC offset.
 * @author D
 */
class LoginResponse(
    @SerializedName("accessToken") val accessToken: String,
    @SerializedName("expiresAt") val expiresAt: String,
)
