package com.daywell.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** @author D */
internal object DayWellShapes {
    val field = RoundedCornerShape(16.dp)
    val record = RoundedCornerShape(18.dp)
    val card = RoundedCornerShape(20.dp)
    val landscape = RoundedCornerShape(24.dp)
    val dialog = RoundedCornerShape(28.dp)
    val pill = CircleShape

    val material = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = field,
        large = card,
        extraLarge = dialog,
    )
}
