package com.daywell.app.feature.profile

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PUT

/** @author A */
internal data class ProfileFields(
    @SerializedName("displayName") val displayName: String?,
    @SerializedName("avatar") val avatar: String,
    @SerializedName("birthYear") val birthYear: Int?,
    @SerializedName("heightCm") val heightCm: Int?,
    @SerializedName("weightKg") val weightKg: Double?,
)

/** @author A */
internal data class Profile(
    @SerializedName("email") val email: String,
    @SerializedName("details") val details: ProfileFields,
    @SerializedName("otherSessions") val otherSessions: Int,
)

/** @author A */
internal interface ProfileApi {
    @GET("profile")
    suspend fun read(): Response<Profile>

    @PUT("profile")
    suspend fun update(@Body fields: ProfileFields): Response<Unit>

    @DELETE("profile/other-sessions")
    suspend fun signOutOthers(): Response<Unit>
}
