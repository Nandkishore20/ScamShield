package com.scamshield.india.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import com.scamshield.india.data.CallManager
import com.scamshield.india.data.model.CallState
import com.scamshield.india.service.ScamSessionManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

private const val TAG = "BootReceiver"

// ══════════════════════════════════════════════════════════════════
//  BOOT RECEIVER — restarts shield monitoring after device reboot
// ══════════════════════════════════════════════════════════════════
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON") {
            Log.d(TAG, "Device booted — ScamShield is ready")
            // CallScreeningService registers automatically via manifest
            // No explicit start needed — Android re-registers it on boot
        }
    }
}

// ══════════════════════════════════════════════════════════════════
//  IN-CALL SERVICE — manages active call UI and audio routing
//  Required to be default phone app for overlay permissions
// ══════════════════════════════════════════════════════════════════
@AndroidEntryPoint
class ScamInCallService : InCallService() {

    @Inject lateinit var callManager: CallManager
    @Inject lateinit var sessionManager: ScamSessionManager

    override fun onCreate() {
        super.onCreate()
        callManager.setInCallService(this)
    }

    override fun onDestroy() {
        callManager.setInCallService(null)
        super.onDestroy()
    }

    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        super.onCallAudioStateChanged(audioState)
        callManager.updateAudioState(audioState)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        val phoneNumber = call.details?.handle?.schemeSpecificPart ?: "Unknown"
        Log.d("InCallService", "Call added: $phoneNumber")
        
        // Resolve contact name
        val contactName = sessionManager.getContactName(phoneNumber)
        
        callManager.updateCall(call)
        // We can update the state with the resolved name
        callManager.updateCallState(CallState(phoneNumber = phoneNumber, callerName = contactName ?: ""))

        // Launch CallActivity
        val intent = Intent(this, com.scamshield.india.ui.CallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        startActivity(intent)

        // Register callback to track call state
        call.registerCallback(object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                when (state) {
                    Call.STATE_ACTIVE -> {
                        Log.d("InCallService", "Call ACTIVE — starting audio capture")
                        startAudioCaptureService(phoneNumber)
                    }
                    Call.STATE_DISCONNECTED -> {
                        Log.d("InCallService", "Call ended")
                        stopAudioCaptureService()
                        callManager.updateCall(null)
                    }
                }
            }
        })
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        callManager.updateCall(null)
        stopAudioCaptureService()
    }

    private fun startAudioCaptureService(phone: String) {
        val intent = Intent(this, AudioCaptureService::class.java).apply {
            action = AudioCaptureService.ACTION_START
            putExtra(AudioCaptureService.EXTRA_PHONE, phone)
            putExtra(AudioCaptureService.EXTRA_VOIP, false)
            putExtra(AudioCaptureService.EXTRA_LANG, "hi")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }

    private fun stopAudioCaptureService() {
        val intent = Intent(this, AudioCaptureService::class.java).apply {
            action = AudioCaptureService.ACTION_STOP
        }
        startService(intent)
    }
}
