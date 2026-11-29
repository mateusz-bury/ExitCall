package com.mateuszbury.exitcall.call

import com.mateuszbury.exitcall.screens.CallScreen

/**
 * Lifecycle decisions for the call surface (`IncomingCallActivity`), kept free of Android
 * types so every branch is covered by JVM unit tests.
 */
object CallSurfacePolicy {

    /** What the call surface must do when it is created, either freshly or after recreation. */
    data class StartDecision(
        val screen: CallScreen,
        /** Close at once: the surface would otherwise show an incoming call that no longer rings (#117). */
        val finishImmediately: Boolean,
        /** Stop `IncomingCallService` alerting because this start is the Answer action. */
        val stopIncomingAlerting: Boolean,
        /** Start `ActiveCallAudioRouter` for the Active Call. */
        val startActiveAudio: Boolean
    )

    /**
     * @param restoredScreen screen saved before an Activity recreation, or `null` for a fresh start.
     * @param answerRequested the launch intent is the notification Answer action.
     * @param incomingCallRinging `IncomingCallService` is ringing an incoming call right now.
     */
    fun decideStart(
        restoredScreen: CallScreen?,
        answerRequested: Boolean,
        incomingCallRinging: Boolean
    ): StartDecision {
        // A saved screen wins over the launch intent: after a slider Answer the intent still
        // describes the incoming call, but the user is already in the Active Call.
        val screen = restoredScreen
            ?: if (answerRequested) CallScreen.ACTIVE_CALL else CallScreen.INCOMING_CALL

        return when (screen) {
            CallScreen.ACTIVE_CALL -> StartDecision(
                screen = CallScreen.ACTIVE_CALL,
                finishImmediately = false,
                // A restored Active Call stopped alerting when it was answered. Stopping the
                // service again could end a newer call that is ringing now.
                stopIncomingAlerting = restoredScreen == null,
                startActiveAudio = true
            )

            CallScreen.INCOMING_CALL -> StartDecision(
                screen = CallScreen.INCOMING_CALL,
                finishImmediately = !incomingCallRinging,
                stopIncomingAlerting = false,
                startActiveAudio = false
            )
        }
    }

    /** The incoming-call finish signal closes the surface only while it still shows Incoming. */
    fun closesOnIncomingCallFinished(screen: CallScreen): Boolean {
        return screen == CallScreen.INCOMING_CALL
    }

    /**
     * Leaving an Active Call by user choice (Home, Recents, opening another app) ends it:
     * the call surface is excluded from Recents and has no ongoing notification, so there is
     * no way back to a call left running in the background (#116). An incoming call keeps
     * ringing, because its notification still offers Answer and Decline.
     */
    fun endsCallWhenUserLeaves(screen: CallScreen): Boolean {
        return screen == CallScreen.ACTIVE_CALL
    }

    /** Reads a value written by `onSaveInstanceState`; a missing or unknown value means "not restored". */
    fun restoredScreen(savedName: String?): CallScreen? {
        return CallScreen.entries.firstOrNull { it.name == savedName }
    }
}
