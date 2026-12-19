package com.daywell.app.core

import java.time.LocalDate
import java.time.ZoneId

// Record days and profile year limits use the same calendar across devices.
private val recordZone = ZoneId.of("Asia/Singapore")

internal fun recordToday(): LocalDate = LocalDate.now(recordZone)
