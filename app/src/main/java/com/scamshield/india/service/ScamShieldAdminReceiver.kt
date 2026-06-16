package com.scamshield.india.service

// ═══════════════════════════════════════════════════════════════
// ScamShieldAdminReceiver.kt
// ═══════════════════════════════════════════════════════════════
import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class ScamShieldAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        Log.d("AdminReceiver", "Device Admin ENABLED ✓")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        Log.d("AdminReceiver", "Device Admin DISABLED")
    }

    override fun onPasswordFailed(context: Context, intent: Intent) {
        Log.d("AdminReceiver", "Password failed attempt")
    }
}
