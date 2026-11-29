package com.mateuszbury.exitcall.diagnostics

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guard for #118. Every log call goes through [ExitCallLog]; no log call
 * references caller identity; warnings and errors (the levels that reach release logcat)
 * do not reference schedule times either.
 */
class LoggingSourcePolicyTest {

    private val sourceRoot: File = listOf(
        File("src/main/java"),
        File("app/src/main/java")
    ).firstOrNull(File::isDirectory)
        ?: error("Cannot locate app/src/main/java from ${File(".").absolutePath}")

    private val kotlinSources: List<File> = sourceRoot
        .walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .toList()

    @Test
    fun scansTheWholeAppSourceTree() {
        assertTrue(
            "Expected the app sources, found ${kotlinSources.size} Kotlin files",
            kotlinSources.size >= 30
        )
        assertTrue(kotlinSources.any { it.name == HELPER_FILE })
    }

    @Test
    fun onlyTheHelperTalksToAndroidLog() {
        val offenders = kotlinSources
            .filter { it.name != HELPER_FILE }
            .filter { file ->
                val text = file.readText()
                text.contains("android.util.Log") || DIRECT_LOG_CALL.containsMatchIn(text)
            }
            .map { it.relativeTo(sourceRoot).invariantSeparatorsPath }

        assertEquals("Use ExitCallLog instead of android.util.Log", emptyList<String>(), offenders)
    }

    @Test
    fun noLogCallReferencesCallerIdentity() {
        assertEquals(emptyList<String>(), logCallsMentioning(ANY_LEVEL_CALL, CALLER_IDENTITY))
    }

    @Test
    fun releaseVisibleLogCallsNeverReferenceScheduleTimes() {
        assertEquals(emptyList<String>(), logCallsMentioning(RELEASE_LEVEL_CALL, SCHEDULE_TIME))
    }

    @Test
    fun callExpressionCoversArgumentsAndTrailingLambda() {
        val source = "ExitCallLog.d(TAG) {\n    \"caller=\${config.callerName}\"\n}\nval next = 1"

        val call = callExpression(source, 0)

        assertTrue(call, call.endsWith("}"))
        assertTrue(call, call.contains("callerName"))
        assertTrue(call, !call.contains("next"))
    }

    private fun logCallsMentioning(call: Regex, forbidden: List<String>): List<String> {
        return kotlinSources.flatMap { file ->
            val text = file.readText()
            call.findAll(text).mapNotNull { match ->
                val expression = callExpression(text, match.range.first)
                forbidden.firstOrNull { expression.contains(it) }?.let { hit ->
                    "${file.name}: '$hit' in ${expression.take(MAX_REPORTED_LENGTH)}"
                }
            }.toList()
        }
    }

    /**
     * Returns the call that starts at [start]: the callee plus its argument list and an
     * optional trailing lambda. Brackets inside string templates are balanced, so counting
     * is enough; the length cap stops an unbalanced literal from swallowing the file.
     */
    private fun callExpression(text: String, start: Int): String {
        val limit = minOf(text.length, start + MAX_CALL_LENGTH)
        var index = start

        while (index < limit && (text[index].isLetterOrDigit() || text[index] == '.')) {
            index++
        }

        var depth = 0
        while (index < limit) {
            val character = text[index]

            if (character == '(' || character == '{') {
                depth++
            } else if (character == ')' || character == '}') {
                depth--
                if (depth == 0) {
                    var next = index + 1
                    while (next < limit && text[next].isWhitespace()) {
                        next++
                    }
                    if (next < limit && text[next] == '{') {
                        index = next
                        continue
                    }
                    return text.substring(start, index + 1)
                }
            } else if (depth == 0 && !character.isWhitespace()) {
                return text.substring(start, index)
            }

            index++
        }

        return text.substring(start, limit)
    }

    private companion object {
        const val HELPER_FILE = "ExitCallLog.kt"
        const val MAX_CALL_LENGTH = 600
        const val MAX_REPORTED_LENGTH = 160

        val DIRECT_LOG_CALL = Regex("""(?<![\w.])Log\.(v|d|i|w|e|wtf|println)\(""")
        val ANY_LEVEL_CALL = Regex("""\bExitCallLog\.(d|i|w|e)\b""")
        val RELEASE_LEVEL_CALL = Regex("""\bExitCallLog\.(w|e)\b""")

        val CALLER_IDENTITY = listOf(
            "callerName",
            "phoneNumber",
            "CallConfig",
            "\$config",
            "\${config"
        )
        val SCHEDULE_TIME = listOf(
            "triggerTime",
            "scheduledCallAtMillis"
        )
    }
}
