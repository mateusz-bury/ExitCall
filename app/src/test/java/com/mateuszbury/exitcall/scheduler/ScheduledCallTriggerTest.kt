package com.mateuszbury.exitcall.scheduler

import com.mateuszbury.exitcall.model.AppSettings
import com.mateuszbury.exitcall.scheduler.ScheduledCallTrigger.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduledCallTriggerTest {

    private val snapshot = AppSettings(
        ringtoneUri = "content://ringtone/7",
        ringtoneName = "Seven",
        vibrate = false,
        ringDurationSeconds = 10,
        missedCallNotificationEnabled = false
    )

    private val events = mutableListOf<String>()
    private val startedWith = mutableListOf<AppSettings?>()
    private val failures = mutableListOf<Pair<Outcome, RuntimeException?>>()

    private fun trigger(
        pendingSnapshot: AppSettings? = snapshot,
        start: (AppSettings?) -> Boolean = { true }
    ) = ScheduledCallTrigger(
        consumePendingSchedule = {
            events += "consume"
            pendingSnapshot
        },
        startCallService = { settings ->
            events += "start"
            startedWith += settings
            start(settings)
        },
        reportStartFailure = { outcome, error ->
            events += "report"
            failures += outcome to error
        }
    )

    @Test
    fun startedCallConsumesTheScheduleOnceBeforeStarting() {
        val outcome = trigger().onAlarm()

        assertEquals(Outcome.STARTED, outcome)
        assertEquals(listOf("consume", "start"), events)
        assertEquals(listOf<AppSettings?>(snapshot), startedWith)
        assertTrue(failures.isEmpty())
    }

    @Test
    fun legacyScheduleWithoutSnapshotStillStartsTheCall() {
        val outcome = trigger(pendingSnapshot = null).onAlarm()

        assertEquals(Outcome.STARTED, outcome)
        assertEquals(listOf<AppSettings?>(null), startedWith)
    }

    @Test
    fun refusedForegroundServiceStartIsReportedNotThrown() {
        val refusal = IllegalStateException("startForegroundService() not allowed")

        val outcome = trigger(start = { throw refusal }).onAlarm()

        assertEquals(Outcome.START_REFUSED, outcome)
        assertEquals(listOf("consume", "start", "report"), events)
        assertEquals(Outcome.START_REFUSED, failures.single().first)
        assertSame(refusal, failures.single().second)
    }

    @Test
    fun securityExceptionIsReportedNotThrown() {
        val outcome = trigger(start = { throw SecurityException("not allowed") }).onAlarm()

        assertEquals(Outcome.START_REFUSED, outcome)
        assertTrue(failures.single().second is SecurityException)
    }

    @Test
    fun unresolvableServiceIsReportedWithoutException() {
        val outcome = trigger(start = { false }).onAlarm()

        assertEquals(Outcome.SERVICE_UNAVAILABLE, outcome)
        assertEquals(Outcome.SERVICE_UNAVAILABLE, failures.single().first)
        assertNull(failures.single().second)
    }

    @Test
    fun failedStartNeverRestoresOrReplaysTheSchedule() {
        trigger(start = { throw IllegalStateException("refused") }).onAlarm()

        assertEquals(1, events.count { it == "consume" })
        assertEquals(1, events.count { it == "start" })
        assertEquals(1, failures.size)
    }

    @Test(expected = AssertionError::class)
    fun errorsThatAreNotRuntimeExceptionsAreNotSwallowed() {
        trigger(start = { throw AssertionError("programming error") }).onAlarm()
    }
}
