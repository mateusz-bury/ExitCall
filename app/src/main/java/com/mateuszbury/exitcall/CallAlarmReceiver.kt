package com.mateuszbury.exitcall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mateuszbury.exitcall.diagnostics.ExitCallLog
import com.mateuszbury.exitcall.model.AppSettings
import com.mateuszbury.exitcall.model.ScheduledCallStore
import com.mateuszbury.exitcall.notification.ScheduledCallFailureNotifier
import com.mateuszbury.exitcall.scheduler.ScheduledCallTrigger

class CallAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        ExitCallLog.d(TAG) { "Scheduled call alarm received" }

        val scheduledCallStore = ScheduledCallStore(appContext)

        val outcome = ScheduledCallTrigger(
            consumePendingSchedule = {
                scheduledCallStore.loadSettingsSnapshot().also {
                    scheduledCallStore.clear()
                }
            },
            startCallService = { settingsSnapshot ->
                startIncomingCallService(appContext, settingsSnapshot)
            },
            reportStartFailure = { failedOutcome, error ->
                reportStartFailure(appContext, failedOutcome, error)
            }
        ).onAlarm()

        ExitCallLog.d(TAG) { "Scheduled call delivery outcome: $outcome" }
    }

    /** @return `false` when Android could not resolve the service; throws when it refuses the start. */
    private fun startIncomingCallService(
        context: Context,
        settingsSnapshot: AppSettings?
    ): Boolean {
        val serviceIntent = Intent(
            context,
            IncomingCallService::class.java
        ).also { incomingCallIntent ->
            settingsSnapshot?.let { settings ->
                IncomingCallService.putSettingsSnapshot(
                    intent = incomingCallIntent,
                    settings = settings
                )
            }
        }

        val startedService = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }

        return startedService != null
    }

    private fun reportStartFailure(
        context: Context,
        outcome: ScheduledCallTrigger.Outcome,
        error: RuntimeException?
    ) {
        // Never include caller identity or the schedule time here: errors reach release logcat.
        ExitCallLog.e(TAG, "Scheduled call could not start: $outcome", error)

        val noticePosted = try {
            ScheduledCallFailureNotifier(context).show()
        } catch (notifyError: RuntimeException) {
            ExitCallLog.e(TAG, "Scheduled call failure notice could not be posted", notifyError)
            false
        }

        if (!noticePosted) {
            ExitCallLog.w(TAG, "Scheduled call failure notice not shown: notifications unavailable")
        }
    }

    private companion object {
        const val TAG = "ExitCallScheduler"
    }
}
