package com.viniciushc3.treino.util

import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

val PT_BR: Locale = Locale.forLanguageTag("pt-BR")
private val zone: ZoneId get() = ZoneId.systemDefault()

private val dayFmt = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", PT_BR)
private val dayYearFmt = DateTimeFormatter.ofPattern("d 'de' MMM 'de' yyyy", PT_BR)
private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", PT_BR)
private val shortDayFmt = DateTimeFormatter.ofPattern("d MMM", PT_BR)
private val monthFmt = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", PT_BR)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun formatDay(millis: Long): String = dayFmt.format(Instant.ofEpochMilli(millis).atZone(zone)).replaceFirstChar { it.uppercase() }
fun formatDayYear(millis: Long): String = dayYearFmt.format(Instant.ofEpochMilli(millis).atZone(zone))
fun formatTime(millis: Long): String = timeFmt.format(Instant.ofEpochMilli(millis).atZone(zone))
fun formatShortDay(date: LocalDate): String = shortDayFmt.format(date)
fun formatMonth(date: LocalDate): String = monthFmt.format(date).replaceFirstChar { it.uppercase() }

fun LocalDate.startOfWeek(): LocalDate = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
fun LocalDate.startMillis(): Long = atStartOfDay(zone).toInstant().toEpochMilli()

/** 3725 -> "1h 02min"; 754 -> "12min 34s" */
fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return when {
        h > 0 -> "${h}h ${"%02d".format(m)}min"
        m > 0 -> "${m}min ${"%02d".format(s)}s"
        else -> "${s}s"
    }
}

/** 754 -> "12:34"; 3725 -> "1:02:05" */
fun formatClock(totalSec: Long): String {
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

fun formatKm(meters: Double): String {
    val nf = NumberFormat.getNumberInstance(PT_BR).apply { maximumFractionDigits = 2; minimumFractionDigits = 2 }
    return nf.format(meters / 1000.0) + " km"
}

/** Ritmo em min/km */
fun formatPace(meters: Double, seconds: Long): String {
    if (meters < 10 || seconds <= 0) return "–"
    val secPerKm = (seconds / (meters / 1000.0)).toLong()
    return "%d:%02d /km".format(secPerKm / 60, secPerKm % 60)
}

fun formatNumber(value: Double, maxDecimals: Int = 1): String {
    val nf = NumberFormat.getNumberInstance(PT_BR).apply { maximumFractionDigits = maxDecimals }
    return nf.format(value)
}

fun formatKg(value: Double?): String = if (value == null) "–" else formatNumber(value, 2)

/** Aceita "62,5" ou "62.5" */
fun parseDecimal(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

/** "8-12" -> 8; "10" -> 10 */
fun firstNumber(text: String): Int? = Regex("\\d+").find(text)?.value?.toIntOrNull()

/** 1RM estimado (Epley) */
fun estimated1Rm(weight: Double, reps: Int): Double = if (reps <= 1) weight else weight * (1 + reps / 30.0)
