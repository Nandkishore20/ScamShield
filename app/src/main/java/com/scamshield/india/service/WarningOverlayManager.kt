package com.scamshield.india.service

import android.content.Context
import android.graphics.PixelFormat
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView
import android.util.Log
import com.scamshield.india.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "OverlayManager"

// ══════════════════════════════════════════════════════════════════
//  WARNING OVERLAY MANAGER
//  Renders system overlays on top of the phone app during a call
//  Requires SYSTEM_ALERT_WINDOW permission
// ══════════════════════════════════════════════════════════════════
@Singleton
class WarningOverlayManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var fullWarningView: View? = null
    private var keywordBannerView: View? = null
    private var countdownTimer: CountDownTimer? = null

    // ─── Show yellow keyword banner (Layer 1 — instant) ─────────────
    fun showKeywordBanner(keyword: String) {
        if (keywordBannerView != null) return  // already showing

        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP }

            // In production, inflate from layout XML
            // For now: programmatic yellow banner
            val banner = TextView(context).apply {
                text = "⚠️ संदिग्ध शब्द: \"$keyword\"\n⚠️ Suspicious word detected!"
                setBackgroundColor(0xFFF0A500.toInt())  // Amber
                setTextColor(0xFF412402.toInt())
                textSize = 14f
                setPadding(24, 16, 24, 16)
            }

            keywordBannerView = banner
            windowManager.addView(banner, params)
            vibrateOnce()

            // Auto-dismiss after 5 seconds (it's just a hint, not a lock)
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                dismissKeywordBanner()
            }, 5000)

        } catch (e: Exception) {
            Log.e(TAG, "Failed to show keyword banner: ${e.message}")
        }
    }

    // ─── Show full-screen warning overlay (Layer 2 — LLM confirmed) ─
    fun showFullWarning(
        scamType   : String,
        riskScore  : Int,
        onOverride : () -> Unit,
        onLock     : () -> Unit,
        countdownSecs: Int = 30
    ) {
        dismissKeywordBanner()
        if (fullWarningView != null) return

        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            )

            // Full screen crimson warning — inflated from layout
            // Programmatic version for MVP:
            val container = android.widget.LinearLayout(context).apply {
                orientation = android.widget.LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(0xEE9A1212.toInt())  // Crimson with opacity
                setPadding(48, 48, 48, 48)
            }

            container.addView(TextView(context).apply {
                text = "🚨 ठगी का प्रयास!\nSCAM ALERT!"
                setTextColor(0xFFFFFFFF.toInt())
                textSize = 28f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 16)
            })

            container.addView(TextView(context).apply {
                text = "यह $scamType कॉल हो सकती है\nThis may be a $scamType call\n\nजोखिम स्कोर / Risk: $riskScore/100"
                setTextColor(0xFFF5C0C0.toInt())  // Crimson 100
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 32)
            })

            // Countdown timer text
            val countdownText = TextView(context).apply {
                textSize = 48f
                setTextColor(0xFFFFFFFF.toInt())
                gravity = Gravity.CENTER
            }
            container.addView(countdownText)

            // Safe button (user override)
            val safeBtn = Button(context).apply {
                text = "✓ यह सुरक्षित है / This is Safe"
                setBackgroundColor(0xFF2A7A2A.toInt())
                setTextColor(0xFFFFFFFF.toInt())
                setOnClickListener {
                    countdownTimer?.cancel()
                    onOverride()
                    dismissAll()
                }
            }
            container.addView(safeBtn)

            fullWarningView = container
            windowManager.addView(container, params)
            vibrateWarning()

            // Start countdown
            countdownTimer = object : CountDownTimer(countdownSecs * 1000L, 1000) {
                override fun onTick(remaining: Long) {
                    countdownText.text = "${remaining / 1000}"
                }
                override fun onFinish() {
                    onLock()
                    dismissAll()
                }
            }.start()

        } catch (e: Exception) {
            Log.e(TAG, "Failed to show warning overlay: ${e.message}")
        }
    }

    // ─── Dismiss all overlays ────────────────────────────────────────
    fun dismissAll() {
        countdownTimer?.cancel()
        dismissKeywordBanner()
        fullWarningView?.let {
            try { windowManager.removeView(it) } catch (e: Exception) { }
        }
        fullWarningView = null
    }

    private fun dismissKeywordBanner() {
        keywordBannerView?.let {
            try { windowManager.removeView(it) } catch (e: Exception) { }
        }
        keywordBannerView = null
    }

    private fun vibrateOnce() {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        vibrator?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun vibrateWarning() {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        vibrator?.vibrate(VibrationEffect.createWaveform(
            longArrayOf(0, 500, 200, 500, 200, 500), -1
        ))
    }
}
