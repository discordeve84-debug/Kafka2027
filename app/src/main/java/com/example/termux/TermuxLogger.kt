package com.example.termux

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

enum class TermuxLogLevel(val label: String) {
    INFO("INFO"),
    SUCCESS("OK"),
    WARN("WARN"),
    ERROR("ERR"),
}

data class TermuxLogEntry(
    val id: Long,
    val timestamp: Long,
    val level: TermuxLogLevel,
    val tag: String,
    val message: String,
) {
    fun formattedTime(): String {
        val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return fmt.format(Date(timestamp))
    }

    fun formattedLine(): String = "[${formattedTime()}] [${level.label}] [$tag] $message"
}

object TermuxLogger {
    private const val MAX_ENTRIES = 250
    private val nextId = AtomicLong(1L)
    private val _logs = MutableStateFlow<List<TermuxLogEntry>>(emptyList())
    val logs: StateFlow<List<TermuxLogEntry>> = _logs.asStateFlow()

    fun info(tag: String, message: String) = append(TermuxLogLevel.INFO, tag, message)

    fun success(tag: String, message: String) = append(TermuxLogLevel.SUCCESS, tag, message)

    fun warn(tag: String, message: String) = append(TermuxLogLevel.WARN, tag, message)

    fun error(tag: String, message: String) = append(TermuxLogLevel.ERROR, tag, message)

    private fun append(level: TermuxLogLevel, tag: String, message: String) {
        val entry = TermuxLogEntry(
            id = nextId.getAndIncrement(),
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            message = message,
        )
        _logs.update { current ->
            val updated = current + entry
            if (updated.size > MAX_ENTRIES) {
                updated.takeLast(MAX_ENTRIES)
            } else {
                updated
            }
        }
    }

    fun clear() {
        _logs.value = emptyList()
    }

    fun exportAllText(): String {
        val snapshot = _logs.value
        if (snapshot.isEmpty()) return ""
        return snapshot.joinToString("\n") { it.formattedLine() }
    }
}
