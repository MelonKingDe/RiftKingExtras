package de.example.riftkingextras.dyes.utils

import de.example.riftkingextras.dyes.settings.categories.Dyes
import java.text.DecimalFormat
import java.util.concurrent.TimeUnit

object StringUtils {

    /**
     * Formats the progress with the current progress format in config.
     */
    fun formatProgress(progress: Double): String {
        val decimals = Dyes.progressFormat.getOrNull(0)?.digitToIntOrNull() ?: 2
        val format = if (Dyes.progressFormat.length < 2) "%" else Dyes.progressFormat.substring(1)
        val newProgress = if ((format.getOrNull(0) ?: '%') == '%') progress * 100.0 else progress
        return DecimalFormat("#${if (decimals > 0) "." else ""}${"#".repeat(decimals)}").format(newProgress) + format
    }

    /**
     * Formats the time of milliseconds to time elapsed string. (e.g. 1 day, 20 hours, 24 minutes, 13 seconds)
     * @param time The time in milliseconds
     */
    fun formatTime(time: Long): String {
        if (time == Long.MAX_VALUE) return "Infinity"
        if (time == 0L) return "0 seconds"

        val days = TimeUnit.MILLISECONDS.toDays(time)
        val hours = TimeUnit.MILLISECONDS.toHours(time) % 24
        val minutes = TimeUnit.MILLISECONDS.toMinutes(time) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(time) % 60
        return buildList {
            if (days > 0) add("$days ${if (days == 1L) "day" else "days"}")
            if (hours > 0) add("$hours ${if (hours == 1L) "hour" else "hours"}")
            if (minutes > 0) add("$minutes ${if (minutes == 1L) "minute" else "minutes"}")
            if (seconds > 0) add("$seconds ${if (seconds == 1L) "second" else "seconds"}")
        }.joinToString(", ")
    }

    /**
     * Formats the time of milliseconds to time elapsed string. (e.g. 1d 20h 24m 13s)
     * @param time The time in milliseconds
     */
    fun formatTimeShort(time: Long, includeDays: Boolean = false): String {
        if (time == Long.MAX_VALUE) return "Infinity"
        if (time == 0L) return "0s"

        val days = if (includeDays) TimeUnit.MILLISECONDS.toDays(time) else 0
        val hours = if (includeDays) TimeUnit.MILLISECONDS.toHours(time) % 24 else TimeUnit.MILLISECONDS.toHours(time)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(time) % 60
        val seconds = TimeUnit.MILLISECONDS.toSeconds(time) % 60

        val timerText = buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0) append("${hours}h ")
            if (minutes > 0) append("${minutes}m ")
            if (seconds > 0) append("${seconds}s")
        }

        return timerText
    }

    fun toOrdinal(number: Int): String {
        val suffix = when {
            (number % 100 in 11..13) -> "th"
            (number % 10) == 1 -> "st"
            (number % 10) == 2 -> "nd"
            (number % 10) == 3 -> "rd"
            else -> "th"
        }
        return "$number$suffix"
    }

    fun String.compareToVersion(other: String): Int {
        val thisParts = this.split(".").mapNotNull { it.toIntOrNull() }
        val otherParts = other.split(".").mapNotNull { it.toIntOrNull() }

        val maxLength = maxOf(thisParts.size, otherParts.size)

        for (i in 0 until maxLength) {
            val thisPart = thisParts.getOrElse(i) { 0 }
            val otherPart = otherParts.getOrElse(i) { 0 }

            if (thisPart != otherPart) {
                return thisPart.compareTo(otherPart)
            }
        }
        return 0
    }
}
