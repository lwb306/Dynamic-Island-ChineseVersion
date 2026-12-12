package com.akira.island.service

import com.akira.island.core.TransferDetails
import com.akira.island.core.TransferDirection
import java.util.Locale

internal object TransferDetailsParser {
    private val rate = Regex("(?<![\\p{N}.,−-])(?<![a-z])(\\d{1,9}(?:[.,]\\d{1,3})?)\\s*(KiB|MiB|GiB|KB|MB|GB|B)\\s*(?:/\\s*(?:sec|s)(?![a-z\\p{N}])|/\\s*秒|每秒)", RegexOption.IGNORE_CASE)
    private val eta = Regex("(?<![\\p{L}\\p{N}])(?:ETA|remaining)\\s*[:=]?\\s*(\\d{1,6})\\s*(seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)(?![\\p{L}])|(?<![\\p{L}\\p{N}−-])(\\d{1,6})\\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?)\\s*(?:left|remaining)(?![\\p{L}])", RegexOption.IGNORE_CASE)

    private val chineseEta = Regex("(?:预计剩余|預計剩餘|剩余|剩餘|还剩|還剩|还需|還需|预计|預計)\\s*[:=]?\\s*(?:约|約)?\\s*([^,。;；\\n]+)")

    fun parse(rawText: String): TransferDetails? {
        if (rawText.length > 4096) return null
        val text = normalizeRecognitionText(rawText)
        val matches = rate.findAll(text).take(2).toList()
        // Two speeds may describe different operations/directions; never guess which belongs here.
        val match = matches.singleOrNull()?.takeUnless {
            text.take(it.range.first).takeLast(2).matches(Regex("\\d[ \\u00a0]"))
        }
        val speed = match?.let {
            val suppliedUnit = it.groupValues[2]
            if (!suppliedUnit.endsWith("B")) return@let null
            val unit = suppliedUnit.lowercase(Locale.ROOT)
            val multiplier = when (unit) {
                "kib" -> 1024.0
                "mib" -> 1048576.0
                "gib" -> 1073741824.0
                "kb" -> 1000.0
                "mb" -> 1000000.0
                "gb" -> 1000000000.0
                else -> 1.0
            }
            it.groupValues[1].replace(',', '.').toDoubleOrNull()?.times(multiplier)?.takeIf { n -> n.isFinite() && n in 0.0..1e12 }
        }
        val direction = match?.let {
            val prefix = text.substring((it.range.first - 24).coerceAtLeast(0), it.range.first).lowercase(Locale.ROOT)
            when {
                Regex("(?:↓|download(?:ing)?|下载|下載)(?:速度|中)?\\s*[:=]?\\s*$").containsMatchIn(prefix) -> TransferDirection.DOWN
                Regex("(?:↑|upload(?:ing)?|上传|上傳)(?:速度|中)?\\s*[:=]?\\s*$").containsMatchIn(prefix) -> TransferDirection.UP
                else -> null
            }
        }
        val estimates = eta.findAll(text).take(2).toList()
        val chinese = chineseEta.findAll(text).take(2).toList()
        val chineseSeconds = chinese.singleOrNull()?.let {
            val duration = it.groupValues[1].trim().removeSuffix("后完成").removeSuffix("後完成").trimEnd()
            ClockScreenParser.parse(duration)?.div(1000)?.takeIf { n -> n in 0..604800 }
        }
        val seconds = if (chinese.isNotEmpty()) chineseSeconds.takeIf { estimates.isEmpty() } else estimates.singleOrNull()?.let {
            if (Regex("^\\s*\\d").containsMatchIn(text.substring(it.range.last + 1))) return@let null
            val start = text.lastIndexOf('\n', it.range.first).let { i -> if (i < 0) 0 else i + 1 }
            val end = text.indexOf('\n', it.range.last).let { i -> if (i < 0) text.length else i }
            val line = text.substring(start, end)
            // Compound durations are deliberately unsupported until parsed as a whole.
            val durationTokens = Regex("\\d+\\s*(?:hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)(?![\\p{L}])", RegexOption.IGNORE_CASE)
            if (durationTokens.findAll(line).take(2).count() > 1) return@let null
            val amount = it.groupValues[1].ifEmpty { it.groupValues[3] }.toLongOrNull() ?: return@let null
            val unit = it.groupValues[2].ifEmpty { it.groupValues[4] }.lowercase(Locale.ROOT)
            val factor = when { unit.startsWith("h") -> 3600L
                unit.startsWith("m") -> 60L; else -> 1L }
            (amount * factor).takeIf { n -> n in 0..604800 }
        }
        return if (speed == null && seconds == null) null else TransferDetails(speed, direction.takeIf { speed != null }, seconds)
    }
}
