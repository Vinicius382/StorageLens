package com.example.domain.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.R
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {

    fun formatBytes(bytes: Long, locale: Locale = Locale.getDefault()): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        if (safeBytes < 1024L) {
            return "$safeBytes B"
        }
        val kb = safeBytes / 1024.0
        if (kb < 1024.0) {
            return String.format(locale, "%.1f KB", kb)
        }
        val mb = kb / 1024.0
        if (mb < 1024.0) {
            return String.format(locale, "%.1f MB", mb)
        }
        val gb = mb / 1024.0
        if (gb < 1024.0) {
            return String.format(locale, "%.2f GB", gb)
        }
        val tb = gb / 1024.0
        return String.format(locale, "%.2f TB", tb)
    }

    fun formatInteger(value: Int, locale: Locale = Locale.getDefault()): String {
        val numberFormat = NumberFormat.getIntegerInstance(locale)
        return numberFormat.format(value)
    }

    fun formatLong(value: Long, locale: Locale = Locale.getDefault()): String {
        val numberFormat = NumberFormat.getIntegerInstance(locale)
        return numberFormat.format(value.coerceAtLeast(0L))
    }

    fun formatPercent(part: Long, total: Long, locale: Locale = Locale.getDefault()): String {
        if (total <= 0L || part <= 0L) return "0%"
        val pct = (part.toDouble() / total.toDouble()) * 100.0
        return when {
            pct < 0.1 -> if (locale.language == "pt") "< 0,1%" else "< 0.1%"
            pct >= 99.95 -> "100%"
            else -> String.format(locale, "%.1f%%", pct)
        }
    }

    fun formatDateTime(
        millis: Long,
        unavailableLabel: String,
        locale: Locale = Locale.getDefault()
    ): String {
        if (millis <= 0L) return unavailableLabel
        return try {
            val pattern = if (locale.language == "pt") "dd/MM/yyyy HH:mm" else "MMM dd, yyyy HH:mm"
            val formatter = DateTimeFormatter.ofPattern(pattern, locale)
                .withZone(ZoneId.systemDefault())
            formatter.format(Instant.ofEpochMilli(millis))
        } catch (_: Exception) {
            unavailableLabel
        }
    }
}

@Composable
fun formatFolderCountsLocalized(subfolders: Int, files: Int): String {
    val foldersText = pluralStringResource(
        R.plurals.count_folders,
        subfolders,
        Formatters.formatInteger(subfolders)
    )
    val filesText = pluralStringResource(
        R.plurals.count_files,
        files,
        Formatters.formatInteger(files)
    )
    return "$foldersText • $filesText"
}

@Composable
fun formatExactBytesLocalized(bytes: Long): String {
    return stringResource(R.string.exact_bytes_format, Formatters.formatLong(bytes))
}

@Composable
fun formatDateTimeLocalized(millis: Long): String {
    val unavailable = stringResource(R.string.date_unavailable)
    return Formatters.formatDateTime(millis, unavailable)
}
