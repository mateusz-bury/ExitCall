package com.mateuszbury.exitcall.scheduler

import com.mateuszbury.exitcall.model.AppSettings

/**
 * Delivery steps for a fired scheduled-call alarm, without Android dependencies.
 *
 * 1. The pending schedule is consumed exactly once, before the start attempt, so a fired
 *    alarm can never be replayed later (expired calls are discarded, never delivered late).
 * 2. A refused start (exception) or an unavailable service (no component returned) is
 *    reported, so the user can be told instead of losing the call silently (#119).
 *
 * @param consumePendingSchedule reads the scheduled settings snapshot (or `null` for a legacy
 *   schedule without one) and clears the pending schedule.
 * @param startCallService starts `IncomingCallService` with the snapshot; returns `false` when
 *   Android reports that the service could not be found.
 * @param reportStartFailure makes a failed start visible; called at most once per alarm.
 */
class ScheduledCallTrigger(
    private val consumePendingSchedule: () -> AppSettings?,
    private val startCallService: (AppSettings?) -> Boolean,
    private val reportStartFailure: (Outcome, RuntimeException?) -> Unit
) {
    enum class Outcome {
        STARTED,
        START_REFUSED,
        SERVICE_UNAVAILABLE
    }

    fun onAlarm(): Outcome {
        val settingsSnapshot = consumePendingSchedule()

        var failure: RuntimeException? = null
        val outcome = try {
            if (startCallService(settingsSnapshot)) {
                Outcome.STARTED
            } else {
                Outcome.SERVICE_UNAVAILABLE
            }
        } catch (error: RuntimeException) {
            // ForegroundServiceStartNotAllowedException (an IllegalStateException),
            // BackgroundServiceStartNotAllowedException and SecurityException all land here.
            failure = error
            Outcome.START_REFUSED
        }

        if (outcome != Outcome.STARTED) {
            reportStartFailure(outcome, failure)
        }

        return outcome
    }
}
