package com.daywell.app.core.model

import com.google.gson.annotations.SerializedName
import java.util.UUID

/**
 * Create once per save action and reuse the same request when retrying.
 * Sleep has no activity. Exercise needs a non-blank activity.
 * @author D
 */
data class CreateRecordRequest(
    @SerializedName("kind") val kind: RecordKind,
    @SerializedName("recordDay") val recordDay: String,
    @SerializedName("durationMin") val durationMin: Int,
    @SerializedName("activity") val activity: String? = null,
    @SerializedName("note") val note: String? = null,
    @SerializedName("requestId") val requestId: String = UUID.randomUUID().toString(),
)

/**
 * PUT replaces the editable fields. Pass the version from the last server response.
 * @author D
 */
data class UpdateRecordRequest(
    @SerializedName("version") val version: Int,
    @SerializedName("kind") val kind: RecordKind,
    @SerializedName("recordDay") val recordDay: String,
    @SerializedName("durationMin") val durationMin: Int,
    @SerializedName("activity") val activity: String?,
    @SerializedName("note") val note: String?,
)
