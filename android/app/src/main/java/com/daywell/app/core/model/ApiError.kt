package com.daywell.app.core.model

import com.google.gson.annotations.SerializedName

/** @author D */
data class ApiError(
    @SerializedName("code") val code: String,
    @SerializedName("detail") val detail: String,
    @SerializedName("traceId") val traceId: String,
)
