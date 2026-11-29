package com.mateuszbury.exitcall.diagnostics

import android.util.Log
import com.mateuszbury.exitcall.BuildConfig

/**
 * The only logging entry point in ExitCall (enforced by `LoggingSourcePolicyTest`).
 *
 * - [d] and [i] are debug-build diagnostics. Their message lambda is not evaluated in
 *   release builds, so release logcat never contains them.
 * - [w] and [e] are always logged. Never put caller name, phone number, schedule time or
 *   any other user data into a log message, at any level.
 */
object ExitCallLog {

    const val TAG = "ExitCall"

    inline fun d(tag: String = TAG, message: () -> String) {
        if (LogPolicy.isEnabled(LogLevel.DEBUG, BuildConfig.DEBUG)) {
            Log.d(tag, message())
        }
    }

    inline fun i(tag: String = TAG, message: () -> String) {
        if (LogPolicy.isEnabled(LogLevel.INFO, BuildConfig.DEBUG)) {
            Log.i(tag, message())
        }
    }

    fun w(tag: String = TAG, message: String, throwable: Throwable? = null) {
        if (!LogPolicy.isEnabled(LogLevel.WARN, BuildConfig.DEBUG)) {
            return
        }

        if (throwable == null) {
            Log.w(tag, message)
        } else {
            Log.w(tag, message, throwable)
        }
    }

    fun e(tag: String = TAG, message: String, throwable: Throwable? = null) {
        if (!LogPolicy.isEnabled(LogLevel.ERROR, BuildConfig.DEBUG)) {
            return
        }

        if (throwable == null) {
            Log.e(tag, message)
        } else {
            Log.e(tag, message, throwable)
        }
    }
}
