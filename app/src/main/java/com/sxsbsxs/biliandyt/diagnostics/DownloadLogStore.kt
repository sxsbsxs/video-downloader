package com.sxsbsxs.biliandyt.diagnostics

import android.content.Context
import com.sxsbsxs.biliandyt.security.SafeLog
import java.io.File

/**
 * Per-task download log kept in app-private storage. Lines are redacted before
 * they are persisted so a shared log cannot leak cookies or signed URLs.
 */
object DownloadLogStore {
    private const val MAX_FILE_BYTES = 256 * 1024
    private const val MAX_LINE_CHARS = 400

    fun logFile(context: Context, taskId: String): File =
        File(File(context.applicationContext.filesDir, "logs"), "$taskId.log")

    @Synchronized
    fun append(context: Context, taskId: String, line: String) {
        val sanitized = sanitize(line)
        if (sanitized.isBlank()) return
        runCatching {
            val file = logFile(context, taskId)
            file.parentFile?.mkdirs()
            if (file.length() > MAX_FILE_BYTES) {
                val tail = file.readText().takeLast(MAX_FILE_BYTES / 2)
                file.writeText(tail)
            }
            file.appendText(sanitized + "\n")
        }
    }

    fun sanitize(line: String): String = SafeLog.redact(line)
        .replace(Regex("""https?://\S+"""), "[URL]")
        .replace(Regex("""[\r\n]+"""), " ")
        .trim()
        .take(MAX_LINE_CHARS)

    fun read(context: Context, taskId: String): String =
        runCatching { logFile(context, taskId).takeIf { it.isFile }?.readText().orEmpty() }
            .getOrDefault("")

    /**
     * Exports only already-redacted per-task logs. URLs are sanitized again at
     * the export boundary so old log files cannot leak signed query strings.
     * A bounded export prevents a large history from exhausting app memory.
     */
    fun exportAll(context: Context, maxBytes: Int = 8 * 1024 * 1024): String {
        require(maxBytes in 1024..32 * 1024 * 1024) { "日志导出大小限制无效。" }
        val directory = File(context.applicationContext.filesDir, "logs")
        val files = directory.listFiles()
            .orEmpty()
            .filter { it.isFile && it.name.endsWith(".log", ignoreCase = true) }
            .sortedByDescending { it.lastModified() }
        if (files.isEmpty()) return "暂无可导出的下载日志。\n"

        return buildString {
            var remaining = maxBytes
            for (file in files) {
                if (remaining <= 0) break
                val safeBody = runCatching {
                    file.readLines(Charsets.UTF_8)
                        .map(::sanitize)
                        .filter(String::isNotBlank)
                        .joinToString("\n")
                }.getOrDefault("")
                if (safeBody.isBlank()) continue
                val header = "\n===== " + file.nameWithoutExtension.take(80) + " =====\n"
                val chunk = header + safeBody + "\n"
                val bounded = chunk.take(remaining / 4)
                append(bounded)
                remaining -= bounded.toByteArray(Charsets.UTF_8).size
            }
            if (remaining <= 0) append("\n[日志导出达到大小上限，较旧日志未包含。]\n")
        }
    }
    fun hasLog(context: Context, taskId: String): Boolean =
        runCatching { logFile(context, taskId).let { it.isFile && it.length() > 0L } }
            .getOrDefault(false)

    fun clear(context: Context, taskId: String) {
        runCatching { logFile(context, taskId).delete() }
    }
}
