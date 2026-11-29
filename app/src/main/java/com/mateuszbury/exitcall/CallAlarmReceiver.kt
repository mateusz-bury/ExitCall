package com.mateuszbury.exitcall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mateuszbury.exitcall.diagnostics.ExitCallLog
import com.mateuszbury.exitcall.model.ScheduledCallStore

class CallAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        ExitCallLog.d { "Scheduled call alarm received" }

        val scheduledCallStore = ScheduledCallStore(context)
        val settingsSnapshot = scheduledCallStore.loadSettingsSnapshot()
        scheduledCallStore.clear()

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

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
