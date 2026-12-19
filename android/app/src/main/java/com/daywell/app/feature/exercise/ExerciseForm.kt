package com.daywell.app.feature.exercise

import com.daywell.app.core.model.CreateRecordRequest
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.UpdateRecordRequest
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import java.time.LocalDate

/** @author C */
internal data class ExerciseForm(
    val day: LocalDate = recordToday(),
    val activity: String = "",
    val minutes: String = "",
    val note: String = "",
) {
    constructor(record: WellnessRecord) : this(
        LocalDate.parse(record.recordDay), record.activity.orEmpty(),
        record.durationMin.toString(), record.note.orEmpty()
    )

    val activityValid get() = activity.isNotBlank() && activity.trim().characters() <= 60
    val minutesValid get() = minutes.matches(Regex("[0-9]+")) && minutes.toIntOrNull() in 1..1440
    val noteValid get() = note.characters() <= 300
    val valid get() = !day.isAfter(recordToday()) && activityValid && minutesValid && noteValid

    fun create() = CreateRecordRequest(
        RecordKind.EXERCISE, day.toString(), minutes.toInt(), activity.trim(), note.ifBlank { null }
    )

    fun update(version: Int) = UpdateRecordRequest(
        version, RecordKind.EXERCISE, day.toString(), minutes.toInt(), activity.trim(), note.ifBlank { null }
    )
}

/** @author C. Count Unicode code points, matching the API and MySQL utf8mb4. */
internal fun String.characters() = codePointCount(0, length)
