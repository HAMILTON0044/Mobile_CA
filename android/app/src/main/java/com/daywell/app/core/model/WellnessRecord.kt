package com.daywell.app.core.model

import com.google.gson.annotations.SerializedName

/**
 * Gson uses SerializedName for JSON. Retrofit uses toString() for query values.
 * @author D
 */
enum class RecordKind {
    @SerializedName("sleep") SLEEP,
    @SerializedName("exercise") EXERCISE;

    override fun toString(): String = name.lowercase()
}

/**
 * recordDay is the Singapore calendar date (yyyy-MM-dd), using the wake date for sleep.
 * @author D
 */
data class WellnessRecord(
    @SerializedName("id") val id: Long,
    @SerializedName("version") val version: Int,
    @SerializedName("kind") val kind: RecordKind,
    @SerializedName("recordDay") val recordDay: String,
    @SerializedName("durationMin") val durationMin: Int,
    @SerializedName("activity") val activity: String?,
    @SerializedName("note") val note: String?,
)
