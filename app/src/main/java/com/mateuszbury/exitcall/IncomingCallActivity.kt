package com.mateuszbury.exitcall

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.mateuszbury.exitcall.audio.ActiveCallAudioRouter
import com.mateuszbury.exitcall.audio.AudioRouteSnapshot
import com.mateuszbury.exitcall.call.CallSurfacePolicy
import com.mateuszbury.exitcall.diagnostics.ExitCallLog
import com.mateuszbury.exitcall.model.CallConfigStore
import com.mateuszbury.exitcall.screens.CallScreen
import com.mateuszbury.exitcall.ui.screens.ActiveCallScreen
import com.mateuszbury.exitcall.ui.screens.IncomingCallScreen
import com.mateuszbury.exitcall.ui.theme.ExitCallBackground
import com.mateuszbury.exitcall.ui.theme.ExitCallTheme

/**
 * Incoming and Active call surface.
 *
 * Runs in its own task, excluded from Recents (`taskAffinity=""`, `excludeFromRecents` in the
 * manifest). Every way of ending a call removes that task, so the user returns to the app or
 * launcher they were using; ExitCall Home appears only if ExitCall itself was in use (#116).
 * The visible screen survives Activity recreation (#117).
 */
class IncomingCallActivity : ComponentActivity() {

    companion object {
        const val EXTRA_START_ACTIVE = "extra_start_active"

        private const val STATE_CALL_SCREEN = "state_call_screen"
    }

    private var currentScreen by mutableStateOf(CallScreen.INCOMING_CALL)
    private var audioRouteSnapshot by mutableStateOf(AudioRouteSnapshot())
    private var callFinishedReceiverRegistered = false

    private val activeCallAudioRouter by lazy {
        ActiveCallAudioRouter(this)
    }

    private val callFinishedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (
                intent?.action == IncomingCallService.ACTION_CALL_FINISHED &&
                CallSurfacePolicy.closesOnIncomingCallFinished(currentScreen)
            ) {
                ExitCallLog.d { "IncomingCallActivity closing after incoming call ended" }

                finishAndRemoveTask()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val start = CallSurfacePolicy.decideStart(
            restoredScreen = CallSurfacePolicy.restoredScreen(
                savedInstanceState?.getString(STATE_CALL_SCREEN)
            ),
            answerRequested = intent.getBooleanExtra(
                EXTRA_START_ACTIVE,
                false
            ),
            incomingCallRinging = IncomingCallService.isIncomingCallRinging
        )

        ExitCallLog.d {
            "Call surface start: screen=${start.screen}, restored=${savedInstanceState != null}, finish=${start.finishImmediately}"
        }

        if (start.finishImmediately) {
            // The call this Incoming screen belonged to already ended (timeout, Decline or
            // process death while recreating). Never show a call that no longer rings.
            finishAndRemoveTask()
            return
        }

        configureSystemBars()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        ContextCompat.registerReceiver(
            this,
            callFinishedReceiver,
            IntentFilter(IncomingCallService.ACTION_CALL_FINISHED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        callFinishedReceiverRegistered = true

        currentScreen = start.screen

        if (start.stopIncomingAlerting) {
            stopIncomingCallService()
        }

        if (start.startActiveAudio) {
            startActiveCallAudio()
        }

        val config = CallConfigStore(this).load()

        setContent {
            ExitCallTheme {
                BackHandler {
                    when (currentScreen) {
                        CallScreen.INCOMING_CALL -> declineIncomingCall()
                        CallScreen.ACTIVE_CALL -> endActiveCall()
                    }
                }

                when (currentScreen) {
                    CallScreen.INCOMING_CALL -> {
                        IncomingCallScreen(
                            config = config,
                            onDecline = {
                                declineIncomingCall()
                            },
                            onAnswer = {
                                stopIncomingCallService()
                                currentScreen = CallScreen.ACTIVE_CALL
                                startActiveCallAudio()
                            }
                        )
                    }

                    CallScreen.ACTIVE_CALL -> {
                        ActiveCallScreen(
                            config = config,
                            availableAudioRoutes = audioRouteSnapshot.availableRoutes,
                            selectedAudioRoute = audioRouteSnapshot.selectedRoute,
                            onAudioRouteSelected = { route ->
                                activeCallAudioRouter.selectRoute(route)
                            },
                            onHangUp = {
                                endActiveCall()
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Home, Recents or opening another app while the Active Call is shown ends the call: the
     * call task is excluded from Recents and the call has no ongoing notification, so a call
     * left running in the background could not be reached again and would keep the
     * communication audio mode. Screen-off, the notification shade and an incoming real
     * phone call do not trigger this callback.
     */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()

        if (CallSurfacePolicy.endsCallWhenUserLeaves(currentScreen)) {
            ExitCallLog.d { "Active call ended because the user left the call screen" }
            endActiveCall()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_CALL_SCREEN, currentScreen.name)
    }

    @Suppress("DEPRECATION")
    private fun configureSystemBars() {
        window.statusBarColor = ExitCallBackground.toArgb()
        window.navigationBarColor = ExitCallBackground.toArgb()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        WindowCompat.getInsetsController(
            window,
            window.decorView
        ).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (
            intent.getBooleanExtra(
                EXTRA_START_ACTIVE,
                false
            )
        ) {
            stopIncomingCallService()
            currentScreen = CallScreen.ACTIVE_CALL
            startActiveCallAudio()
        }
    }

    override fun onDestroy() {
        activeCallAudioRouter.stop()

        if (callFinishedReceiverRegistered) {
            unregisterReceiver(callFinishedReceiver)
            callFinishedReceiverRegistered = false
        }

        super.onDestroy()
    }

    private fun declineIncomingCall() {
        stopIncomingCallService()
        finishAndRemoveTask()
    }

    /** Hang Up and Active Back: Return to Android (the previous app or launcher). */
    private fun endActiveCall() {
        activeCallAudioRouter.stop()
        finishAndRemoveTask()
    }

    private fun startActiveCallAudio() {
        activeCallAudioRouter.start { snapshot ->
            audioRouteSnapshot = snapshot
        }
    }

    private fun stopIncomingCallService() {
        stopService(
            Intent(
                this,
                IncomingCallService::class.java
            )
        )
    }
}
