package com.scamshield.india.ui

import android.os.Build
import android.os.Bundle
import android.telecom.Call
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.scamshield.india.data.CallManager
import com.scamshield.india.data.model.CallState
import com.scamshield.india.service.AudioCaptureService
import com.scamshield.india.ui.screens.PremiumCallScreen
import com.scamshield.india.ui.theme.ScamShieldTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CallActivity : ComponentActivity() {

    @Inject lateinit var callManager: CallManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Window configuration for in-call UI
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                        WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        setContent {
            ScamShieldTheme {
                val call by callManager.currentCall.collectAsState()
                val liveState by callManager.callState.collectAsState()

                // Merge system call state into our UI state
                val mergedState = liveState.copy(
                    isActive = call?.state == Call.STATE_ACTIVE,
                    phoneNumber = call?.details?.handle?.schemeSpecificPart ?: liveState.phoneNumber
                )

                PremiumCallScreen(
                    callState = mergedState,
                    onAnswer = { callManager.answer() },
                    onHangup = { callManager.disconnect() },
                    onSafe = { 
                        callManager.updateCallState(mergedState.copy(isSafe = true, confidenceScore = 0))
                        // In a full implementation, we might also stop the AudioCaptureService or notify it to stop monitoring
                    },
                    onMute = { muted -> callManager.setMute(muted) },
                    onSpeaker = { enabled -> callManager.setSpeaker(enabled) }
                )

                // Close activity if call is null
                if (call == null) {
                    finish()
                }
            }
        }

        // Observe real-time transcription and scoring from AudioCaptureService
        lifecycleScope.launch {
            // Note: In a real app, we'd bind to the service to get the latest state flow
            // For now, we assume AudioCaptureService is running and we can access its state if we had a reference
            // A better way is to have CallManager or a shared repository hold this state.
        }
    }
}
