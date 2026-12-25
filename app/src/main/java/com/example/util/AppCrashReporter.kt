package com.example.util

import android.content.Context
import com.example.data.security.SecurityScanner
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

data class CrashRecord(
    val timestampMs: Long,
    val thread: String,
    val exceptionClass: String,
    val message: String,
    val topFrame: String,
)

object AppCrashReporter {
    private const val CRASH_DIR = "crash_reports"
    private const val CRASH_FILE = "crash_log.json"
    private const val MAX_CRASH_ENTRIES = 20
    private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

    private val installed = AtomicBoolean(false)
    private val fileLock = Any()

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordExceptionSync(
                    context = appContext,
                    throwable = throwable,
                    threadName = thread.name,
                    nowMs = System.currentTimeMillis(),
                )
            } catch (_: Throwable) {
                // Never throw inside uncaught exception handler
            } finally {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun recordExceptionSync(
        context: Context,
        throwable: Throwable,
        threadName: String = Thread.currentThread().name,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val dir = File(context.applicationContext.filesDir, CRASH_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, CRASH_FILE)
        val topFrame = throwable.stackTrace.firstOrNull()?.let { el ->
            "${el.className}.${el.methodName}(${el.fileName ?: "?"}:${el.lineNumber})"
        }.orEmpty()
        val rawMsg = throwable.message?.take(300).orEmpty()
        val maskedMsg = SecurityScanner.maskSensitiveInText(rawMsg)
        val newRecord = CrashRecord(
            timestampMs = nowMs,
            thread = threadName.ifBlank { "unknown" }.take(64),
            exceptionClass = throwable.javaClass.name,
            message = maskedMsg,
            topFrame = topFrame.take(180),
        )

        synchronized(fileLock) {
            val existing = readAllLocked(file)
            val updated = (listOf(newRecord) + existing).take(MAX_CRASH_ENTRIES)
            val arr = JSONArray()
            updated.forEach { rec ->
                arr.put(
                    JSONObject().apply {
                        put("timestampMs", rec.timestampMs)
                        put("thread", rec.thread)
                        put("exceptionClass", rec.exceptionClass)
                        put("message", rec.message)
                        put("topFrame", rec.topFrame)
                    },
                )
            }
            val tmpFile = File(dir, "$CRASH_FILE.tmp")
            tmpFile.writeText(arr.toString(), Charsets.UTF_8)
            if (!tmpFile.renameTo(file)) {
                file.writeText(arr.toString(), Charsets.UTF_8)
                tmpFile.delete()
            }
        }
    }

    fun getRecentCrashes24h(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
    ): List<CrashRecord> {
        val file = File(File(context.applicationContext.filesDir, CRASH_DIR), CRASH_FILE)
        val cutoff = nowMs - TWENTY_FOUR_HOURS_MS
        val records = synchronized(fileLock) { readAllLocked(file) }
        return records.filter { it.timestampMs >= cutoff }
    }

    fun clear(context: Context) {
        val file = File(File(context.applicationContext.filesDir, CRASH_DIR), CRASH_FILE)
        synchronized(fileLock) {
            if (file.exists()) {
                file.delete()
            }
        }
    }

    private fun readAllLocked(file: File): List<CrashRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val raw = file.readText(Charsets.UTF_8)
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val ts = obj.optLong("timestampMs", 0L)
                    val cls = obj.optString("exceptionClass").trim()
                    if (ts <= 0L || cls.isEmpty()) continue
                    add(
                        CrashRecord(
                            timestampMs = ts,
                            thread = obj.optString("thread"),
                            exceptionClass = cls,
                            message = obj.optString("message"),
                            topFrame = obj.optString("topFrame"),
                        ),
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
