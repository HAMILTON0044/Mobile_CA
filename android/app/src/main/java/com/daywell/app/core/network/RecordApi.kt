package com.daywell.app.core.network

import com.daywell.app.core.model.CreateRecordRequest
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.RecordPage
import com.daywell.app.core.model.UpdateRecordRequest
import com.daywell.app.core.model.WellnessRecord
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * All routes are relative to /api/v1/ and require the signed-in user's token.
 * @author D
 */
interface RecordApi {
    /** Inclusive dates (yyyy-MM-dd). Omit kind to retrieve both record types. */
    @GET("records")
    suspend fun listRecords(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("kind") kind: RecordKind? = null,
        @Query("limit") limit: Int = 20,
        @Query("cursor") cursor: String? = null,
    ): Response<RecordPage>

    @GET("records/{id}")
    suspend fun getRecord(@Path("id") id: Long): Response<WellnessRecord>

    @POST("records")
    suspend fun addRecord(@Body request: CreateRecordRequest): Response<WellnessRecord>

    @PUT("records/{id}")
    suspend fun editRecord(
        @Path("id") id: Long,
        @Body request: UpdateRecordRequest,
    ): Response<WellnessRecord>

    @DELETE("records/{id}")
    suspend fun deleteRecord(
        @Path("id") id: Long,
        @Query("version") version: Int,
    ): Response<Unit>
}
