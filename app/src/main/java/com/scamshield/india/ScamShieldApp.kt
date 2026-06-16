package com.scamshield.india

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ScamShieldApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return

        // Persistent shield active channel
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SHIELD_ACTIVE,
                "ScamShield Active",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when ScamShield is monitoring your calls"
                setShowBadge(false)
            }
        )

        // Scam alert channel — high importance
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_SCAM_ALERT,
                "Scam Alert",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent alerts when a scam call is detected"
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
            }
        )

        // Family notification channel
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_FAMILY_NOTIFY,
                "Family Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Updates sent to family contacts"
            }
        )

        // Call analysis channel
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_CALL_ANALYSIS,
                "Call Analysis",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background call analysis progress"
                setShowBadge(false)
            }
        )
    }

    companion object {
        const val CHANNEL_SHIELD_ACTIVE = "shield_active"
        const val CHANNEL_SCAM_ALERT = "scam_alert"
        const val CHANNEL_FAMILY_NOTIFY = "family_notify"
        const val CHANNEL_CALL_ANALYSIS = "call_analysis"
    }
}
