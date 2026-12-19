package com.daywell.app.core.model

import com.google.gson.annotations.SerializedName

/**
 * Pass nextCursor unchanged to load the next page. Null means the last page.
 * @author D
 */
data class RecordPage(
    @SerializedName("items") val items: List<WellnessRecord>,
    @SerializedName("nextCursor") val nextCursor: String?,
)
