package com.example.personalaccountant.utils

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

fun calculateNextMonthlyDueDate(
    dayOfMonth: Int,
    fromDate: LocalDate = LocalDate.now()
): LocalDate {
    val safeDay = dayOfMonth.coerceIn(1, 31)
    val candidate = fromDate.withValidDayOfMonth(safeDay)
    return if (candidate.isBefore(fromDate)) {
        fromDate.plusMonths(1).withValidDayOfMonth(safeDay)
    } else {
        candidate
    }
}

fun LocalDate.withValidDayOfMonth(dayOfMonth: Int): LocalDate {
    return withDayOfMonth(dayOfMonth.coerceAtMost(lengthOfMonth()))
}

fun LocalDate.startOfDayMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
    return atStartOfDay(zoneId).toInstant().toEpochMilli()
}

fun Long.toLocalDate(zoneId: ZoneId = ZoneId.systemDefault()): LocalDate {
    return Instant.ofEpochMilli(this).atZone(zoneId).toLocalDate()
}

fun daysBetweenMillis(start: Long, end: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
    return ChronoUnit.DAYS.between(start.toLocalDate(zoneId), end.toLocalDate(zoneId))
}
