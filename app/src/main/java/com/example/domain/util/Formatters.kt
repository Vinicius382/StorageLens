package com.example.domain.util

import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val ptBrLocale = Locale.forLanguageTag("pt-BR")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", ptBrLocale)
        .withZone(ZoneId.systemDefault())

    fun formatBytes(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        if (safeBytes < 1024L) {
            return "$safeBytes B"
        }
        val kb = safeBytes / 1024.0
        if (kb < 1024.0) {
            return String.format(ptBrLocale, "%.1f KB", kb)
        }
        val mb = kb / 1024.0
        if (mb < 1024.0) {
            return String.format(ptBrLocale, "%.1f MB", mb)
        }
        val gb = mb / 1024.0
        if (gb < 1024.0) {
            return String.format(ptBrLocale, "%.2f GB", gb)
        }
        val tb = gb / 1024.0
        return String.format(ptBrLocale, "%.2f TB", tb)
    }

    fun formatExactBytes(bytes: Long): String {
        val numberFormat = NumberFormat.getIntegerInstance(ptBrLocale)
        return "${numberFormat.format(bytes.coerceAtLeast(0L))} bytes"
    }

    fun formatInteger(value: Int): String {
        val numberFormat = NumberFormat.getIntegerInstance(ptBrLocale)
        return numberFormat.format(value)
    }

    fun formatPercent(part: Long, total: Long): String {
        if (total <= 0L || part <= 0L) return "0%"
        val pct = (part.toDouble() / total.toDouble()) * 100.0
        return when {
            pct < 0.1 -> "< 0,1%"
            pct >= 99.95 -> "100%"
            pct >= 10.0 -> String.format(ptBrLocale, "%.1f%%", pct)
            else -> String.format(ptBrLocale, "%.1f%%", pct)
        }
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return "Data indisponível"
        return try {
            dateTimeFormatter.format(Instant.ofEpochMilli(millis))
        } catch (_: Exception) {
            "Data indisponível"
        }
    }

    fun formatFolderCounts(subfolders: Int, files: Int): String {
        val foldersLabel = if (subfolders == 1) "1 pasta" else "${formatInteger(subfolders)} pastas"
        val filesLabel = if (files == 1) "1 arquivo" else "${formatInteger(files)} arquivos"
        return "$foldersLabel • $filesLabel"
    }
}
