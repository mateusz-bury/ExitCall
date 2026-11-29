package com.mateuszbury.exitcall.call

import com.mateuszbury.exitcall.call.CallSurfacePolicy.StartDecision
import com.mateuszbury.exitcall.screens.CallScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallSurfacePolicyTest {

    private val showIncoming = StartDecision(
        screen = CallScreen.INCOMING_CALL,
        finishImmediately = false,
        stopIncomingAlerting = false,
        startActiveAudio = false
    )

    private val closeStaleIncoming = showIncoming.copy(finishImmediately = true)

    private val answerNow = StartDecision(
        screen = CallScreen.ACTIVE_CALL,
        finishImmediately = false,
        stopIncomingAlerting = true,
        startActiveAudio = true
    )

    private val resumeActive = answerNow.copy(stopIncomingAlerting = false)

    @Test
    fun freshFullScreenLaunchShowsRingingIncomingCall() {
        assertEquals(showIncoming, decide(restored = null, answer = false, ringing = true))
    }

    @Test
    fun freshLaunchForAnEndedCallClosesInsteadOfShowingStaleIncoming() {
        assertEquals(closeStaleIncoming, decide(restored = null, answer = false, ringing = false))
    }

    @Test
    fun notificationAnswerStopsAlertingAndOpensActiveCall() {
        assertEquals(answerNow, decide(restored = null, answer = true, ringing = true))
    }

    @Test
    fun notificationAnswerRacingTheEndOfTheCallKeepsCurrentBehaviour() {
        // Which terminal outcome wins this race is decided by the call-outcome recorder (#121).
        assertEquals(answerNow, decide(restored = null, answer = true, ringing = false))
    }

    @Test
    fun recreatedIncomingStaysWhileTheCallStillRings() {
        assertEquals(showIncoming, decide(restored = CallScreen.INCOMING_CALL, answer = false, ringing = true))
    }

    @Test
    fun recreatedIncomingClosesWhenTheCallEndedMeanwhile() {
        assertEquals(closeStaleIncoming, decide(restored = CallScreen.INCOMING_CALL, answer = false, ringing = false))
    }

    @Test
    fun savedScreenWinsOverTheLaunchIntent() {
        // After a slider Answer the launch intent still is the full-screen intent.
        assertEquals(resumeActive, decide(restored = CallScreen.ACTIVE_CALL, answer = false, ringing = false))
        assertEquals(closeStaleIncoming, decide(restored = CallScreen.INCOMING_CALL, answer = true, ringing = false))
    }

    @Test
    fun recreatedActiveCallNeverStopsANewerRingingCall() {
        for (answer in listOf(false, true)) {
            assertEquals(resumeActive, decide(restored = CallScreen.ACTIVE_CALL, answer = answer, ringing = true))
        }
    }

    @Test
    fun lateIncomingFinishSignalNeverClosesAnActiveCall() {
        assertTrue(CallSurfacePolicy.closesOnIncomingCallFinished(CallScreen.INCOMING_CALL))
        assertFalse(CallSurfacePolicy.closesOnIncomingCallFinished(CallScreen.ACTIVE_CALL))
    }

    @Test
    fun leavingByUserChoiceEndsOnlyAnActiveCall() {
        assertTrue(CallSurfacePolicy.endsCallWhenUserLeaves(CallScreen.ACTIVE_CALL))
        assertFalse(CallSurfacePolicy.endsCallWhenUserLeaves(CallScreen.INCOMING_CALL))
    }

    @Test
    fun savedScreenNamesRoundTrip() {
        CallScreen.entries.forEach { screen ->
            assertEquals(screen, CallSurfacePolicy.restoredScreen(screen.name))
        }
    }

    @Test
    fun missingOrUnknownSavedScreenMeansFreshStart() {
        assertNull(CallSurfacePolicy.restoredScreen(null))
        assertNull(CallSurfacePolicy.restoredScreen(""))
        assertNull(CallSurfacePolicy.restoredScreen("RINGING"))
        assertNull(CallSurfacePolicy.restoredScreen("active_call"))
    }

    private fun decide(restored: CallScreen?, answer: Boolean, ringing: Boolean): StartDecision {
        return CallSurfacePolicy.decideStart(
            restoredScreen = restored,
            answerRequested = answer,
            incomingCallRinging = ringing
        )
    }
}
