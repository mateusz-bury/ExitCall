package com.mateuszbury.exitcall.diagnostics

enum class LogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR
}

/**
 * Decides which log levels reach logcat. Pure Kotlin so both build types are unit-tested.
 *
 * Debug and info diagnostics exist only in debug builds. Warnings and errors are kept in
 * release builds because they explain failures on a user's device; their messages must
 * therefore never contain caller name, phone number or schedule time (#118).
 */
object LogPolicy {

    fun isEnabled(level: LogLevel, debugBuild: Boolean): Boolean {
        return when (level) {
            LogLevel.DEBUG,
            LogLevel.INFO -> debugBuild

            LogLevel.WARN,
            LogLevel.ERROR -> true
        }
    }
}
