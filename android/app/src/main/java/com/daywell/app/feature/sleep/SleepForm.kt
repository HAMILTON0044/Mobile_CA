package com.daywell.app.feature.sleep

import com.daywell.app.core.model.CreateRecordRequest
import com.daywell.app.core.model.RecordKind
import com.daywell.app.core.model.UpdateRecordRequest
import com.daywell.app.core.model.WellnessRecord
import com.daywell.app.core.recordToday
import com.daywell.app.feature.exercise.characters
import com.daywell.app.feature.exercise.exerciseMinutes
import java.time.LocalDate

/** Wake-up day in Singapore. @author D */
internal data class SleepForm(
    val day: LocalDate = recordToday(),
    val hours: String = "",
    val minutes: String = "",
    val note: String = "",
) {
    constructor(record: WellnessRecord) : this(
        LocalDate.parse(record.recordDay), (record.durationMin / 60).toString(),
        (record.durationMin % 60).toString(), record.note.orEmpty(),
    )

    val duration get() = exerciseMinutes(hours, minutes)
    val valid get() = day <= recordToday() && duration != null && note.characters() <= 300

    fun create() = CreateRecordRequest(
        RecordKind.SLEEP, day.toString(), requireNotNull(duration), note = note.ifBlank { null },
    )

    fun update(version: Int) = UpdateRecordRequest(
        version, RecordKind.SLEEP, day.toString(), requireNotNull(duration), null, note.ifBlank { null },
    )
}
