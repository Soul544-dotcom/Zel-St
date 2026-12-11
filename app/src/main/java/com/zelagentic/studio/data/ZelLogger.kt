package com.zelagentic.studio.data

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Structured, in-app logger. Every entry is mirrored to logcat and kept in a
 * bounded ring buffer that the Command Center screen renders live.
 */
data class LogEntry(
    val timestamp: Long,
    val level: String,
    val tag: String,
    val method: String,
    val message: String,
    val exceptionType: String,
    val stackTrace: String
)

object ZelLogger {

    val entries = MutableStateFlow<List<LogEntry>>(emptyList())

    private const val MAX_ENTRIES = 400

    fun error(tag: String, method: String, message: String, throwable: Throwable? = null) {
        val exceptionType = throwable?.javaClass?.name ?: ""
        val stackTrace = throwable?.stackTraceToString() ?: ""
        val suffix = if (throwable != null) "\n$stackTrace" else ""
        Log.e(tag, "[$method] $message$suffix")
        record("ERROR", tag, method, message, exceptionType, stackTrace)
    }

    fun warn(tag: String, method: String, message: String) {
        Log.w(tag, "[$method] $message")
        record("WARN", tag, method, message, "", "")
    }

    fun info(tag: String, method: String, message: String) {
        Log.i(tag, "[$method] $message")
        record("INFO", tag, method, message, "", "")
    }

    fun clear() {
        entries.value = emptyList()
    }

    private fun record(
        level: String,
        tag: String,
        method: String,
        message: String,
        exceptionType: String,
        stackTrace: String
    ) {
        val entry = LogEntry(
            timestamp = System.currentTimeMillis(),
            level = level,
            tag = tag,
            method = method,
            message = message,
            exceptionType = exceptionType,
            stackTrace = stackTrace
        )
        val updated = entries.value + entry
        entries.value = if (updated.size > MAX_ENTRIES) {
            updated.subList(updated.size - MAX_ENTRIES, updated.size).toList()
        } else {
            updated
        }
    }
}
