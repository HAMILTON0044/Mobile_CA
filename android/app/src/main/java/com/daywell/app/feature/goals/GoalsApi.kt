package com.daywell.app.feature.goals

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT

/** A null target means the user has not set that goal. @author A */
data class DailyGoals(
    @SerializedName("sleepMin") val sleepMin: Int?,
    @SerializedName("exerciseMin") val exerciseMin: Int?,
)

/** @author A */
interface GoalsApi {
    @GET("goals")
    suspend fun read(): Response<DailyGoals>

    @PUT("goals")
    suspend fun update(@Body goals: DailyGoals): Response<Unit>
}
