package com.scamshield.india.service

import android.content.Context
import android.telephony.SmsManager
import android.util.Log
import com.scamshield.india.data.local.FamilyContactDao
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "FamilyNotifier"

// ══════════════════════════════════════════════════════════════════
//  FAMILY NOTIFIER
//  Sends SMS alerts to registered family contacts when a scam
//  is detected or device is locked
// ══════════════════════════════════════════════════════════════════
@Singleton
class FamilyNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val familyContactDao: FamilyContactDao
) {

    // ─── Notify family of scam detection ─────────────────────────────
    suspend fun notifyScamDetected(
        phoneNumber : String,
        transcript  : String,
        pattern     : String,
        riskScore   : Int
    ) {
        val contacts = familyContactDao.getLockNotifyContacts()
        if (contacts.isEmpty()) {
            Log.w(TAG, "No family contacts registered for notifications")
            return
        }

        val truncated = transcript.take(200).let {
            if (transcript.length > 200) "$it..." else it
        }

        val message = buildSmsMessage(phoneNumber, pattern, riskScore, truncated)

        contacts.forEach { contact ->
            sendSms(contact.phone, message)
            Log.d(TAG, "SMS sent to ${contact.name} (${contact.phone})")
        }
    }

    // ─── Notify family of warning (not yet locked) ────────────────────
    suspend fun notifyScamWarning(
        phoneNumber : String,
        pattern     : String,
        riskScore   : Int
    ) {
        val contacts = familyContactDao.getWarnNotifyContacts()
        val message = """
🛡️ ScamShield सूचना | Warning

${getElderPhoneLabel()}पर संदिग्ध कॉल आई है।
A suspicious call has been detected.

कॉलर: $phoneNumber
पैटर्न: $pattern
जोखिम स्कोर: $riskScore/100

ScamShield ने चेतावनी दिखाई है। 
ScamShield is showing a warning on the device.
        """.trimIndent()

        contacts.forEach { contact ->
            sendSms(contact.phone, message)
        }
    }

    // ─── Build full scam SMS ─────────────────────────────────────────
    private fun buildSmsMessage(
        phone     : String,
        pattern   : String,
        score     : Int,
        transcript: String
    ): String = """
🚨 ScamShield ALERT — ठगी का प्रयास रोका गया!

आपके परिवार के फ़ोन पर ठगी कॉल आई थी।
A SCAM CALL was blocked on your family member's phone.

📞 Scammer Number: $phone
🎯 Scam Type: $pattern  
📊 Risk Score: $score/100

📝 Call Transcript (partial):
"$transcript"

✅ Device has been locked for protection.
किसी भी संदेह में +1800 11 6666 (Cyber Crime Helpline) पर कॉल करें।
    """.trimIndent()

    // ─── Send SMS via SmsManager ─────────────────────────────────────
    private fun sendSms(phone: String, message: String) {
        try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            // Split long messages
            val parts = smsManager.divideMessage(message)
            if (parts.size == 1) {
                smsManager.sendTextMessage(phone, null, message, null, null)
            } else {
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS to $phone: ${e.message}")
        }
    }

    private fun getElderPhoneLabel() = "Elder's phone"
}
