package com.ridchive.myowntracker.domain.calculator

import kotlin.math.roundToInt

/**
 * Pure parser and formatter for DURATION habits using `jam.menit` notation.
 * Always stores values internally as whole minutes so `2.30 + 1.47 = 257 min = 4j 17m`.
 */
object DurationParser {

    fun fromHoursAndMinutes(hours: Int, minutes: Int): Result<Int> {
        if (hours < 0) {
            return Result.failure(IllegalArgumentException("Jam tidak boleh negatif"))
        }
        if (minutes !in 0..59) {
            return Result.failure(IllegalArgumentException("Menit harus antara 00–59"))
        }
        return Result.success(hours * 60 + minutes)
    }

    fun parseToMinutes(raw: String): Result<Int> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Durasi tidak boleh kosong"))
        }
        if (trimmed.startsWith("-")) {
            return Result.failure(IllegalArgumentException("Durasi tidak boleh negatif"))
        }

        val separator = when {
            trimmed.contains('.') && trimmed.contains(':') -> {
                return Result.failure(
                    IllegalArgumentException("Format durasi tidak valid. Gunakan jam.menit (contoh: 2.30)")
                )
            }
            trimmed.contains('.') -> '.'
            trimmed.contains(':') -> ':'
            else -> null
        }

        if (separator == null) {
            val hours = trimmed.toIntOrNull()
                ?: return Result.failure(
                    IllegalArgumentException("Format durasi tidak valid. Gunakan jam.menit (contoh: 2.30)")
                )
            return fromHoursAndMinutes(hours, 0)
        }

        val parts = trimmed.split(separator)
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return Result.failure(
                IllegalArgumentException("Format durasi tidak valid. Gunakan jam.menit (contoh: 2.30)")
            )
        }

        val hours = parts[0].toIntOrNull()
            ?: return Result.failure(IllegalArgumentException("Nilai jam tidak valid"))
        val minutePart = parts[1]
        if (minutePart.length > 2 || !minutePart.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Menit harus 1–2 digit antara 00–59"))
        }
        val minutes = minutePart.toInt()
        return fromHoursAndMinutes(hours, minutes)
    }

    fun formatHuman(totalMinutes: Double): String = formatHuman(totalMinutes.roundToInt())

    fun formatHuman(totalMinutes: Int): String {
        val safeMinutes = totalMinutes.coerceAtLeast(0)
        val hours = safeMinutes / 60
        val minutes = safeMinutes % 60
        return when {
            hours == 0 -> "${minutes}m"
            minutes == 0 -> "${hours}j"
            else -> "${hours}j ${minutes}m"
        }
    }

    /** Compact cell representation like `2.30` or `1.47` (empty string for 0). */
    fun formatCompact(totalMinutes: Double): String = formatCompact(totalMinutes.roundToInt())

    fun formatCompact(totalMinutes: Int): String {
        if (totalMinutes <= 0) return ""
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return "$hours.${minutes.toString().padStart(2, '0')}"
    }
}
