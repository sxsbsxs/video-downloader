package com.sxsbsxs.videodownloader.diagnostics
import com.sxsbsxs.videodownloader.security.SafeLog
object DiagnosticSanitizer {
 fun redact(input: String): String = SafeLog.redact(input).take(20000)
}
