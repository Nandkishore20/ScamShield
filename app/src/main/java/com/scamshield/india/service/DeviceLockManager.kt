package com.scamshield.india.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import com.scamshield.india.R
import com.scamshield.india.ScamShieldApp
import androidx.core.app.NotificationCompat

private const val TAG = "DeviceLock"

// ══════════════════════════════════════════════════════════════════
//  DEVICE LOCK MANAGER
//  Uses DevicePolicyManager to instantly lock the screen
//  when a confirmed scam is detected
// ══════════════════════════════════════════════════════════════════
object DeviceLockManager {

    fun lockDevice(context: Context) {
        try {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            val adminComponent = ComponentName(context, ScamShieldAdminReceiver::class.java)

            if (dpm.isAdminActive(adminComponent)) {
                Log.w(TAG, "🔒 LOCKING DEVICE — scam confirmed!")
                showLockNotification(context)
                dpm.lockNow()
            } else {
                Log.e(TAG, "Device admin not active — cannot lock")
                requestDeviceAdmin(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to lock device: ${e.message}")
        }
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(context, ScamShieldAdminReceiver::class.java)
        return dpm.isAdminActive(adminComponent)
    }

    fun requestDeviceAdmin(context: Context) {
        val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                ComponentName(context, ScamShieldAdminReceiver::class.java))
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "ScamShield needs this to lock your phone instantly when a scam is detected")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }

    private fun showLockNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as android.app.NotificationManager

        val notification = NotificationCompat.Builder(context, ScamShieldApp.CHANNEL_SCAM_ALERT)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle("🚨 SCAM कॉल ब्लॉक किया गया | SCAM CALL BLOCKED")
            .setContentText("यह एक ठगी कॉल थी। आपका फ़ोन सुरक्षा के लिए लॉक किया गया है।")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("This call has been identified as a SCAM.\nYour device has been locked to protect you.\nYour family contact has been notified."))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(false)
            .build()

        nm.notify(9999, notification)
    }
}
