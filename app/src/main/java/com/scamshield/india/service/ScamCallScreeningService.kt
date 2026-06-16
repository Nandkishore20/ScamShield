package com.scamshield.india.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

private const val TAG = "ScamScreening"

/**
 * Service to screen incoming calls and identify potential scams.
 * Requires the app to be the default Caller ID & Spam app.
 */
@AndroidEntryPoint
class ScamCallScreeningService : CallScreeningService() {

    @Inject lateinit var sessionManager: ScamSessionManager

    override fun onScreenCall(callDetails: Call.Details) {
        val phoneNumber = callDetails.handle?.schemeSpecificPart ?: ""
        Log.d(TAG, "Screening call from: $phoneNumber")

        // Perform lookups on a background thread using runBlocking. 
        // CallScreeningService expects a response quickly, but we need to check our database/contacts.
        val (isKnownScamNum, isFamilyContact, isInContacts) = try {
            runBlocking(Dispatchers.IO) {
                val scam = sessionManager.isKnownScamNumber(phoneNumber)
                val family = sessionManager.isFamilyContact(phoneNumber)
                val inContacts = sessionManager.isInContacts(phoneNumber)
                Triple(scam, family, inContacts)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking phone number", e)
            Triple(false, false, false)
        }

        val isVoip = callDetails.hasProperty(Call.Details.PROPERTY_IS_EXTERNAL_CALL)

        val response = when {
            isFamilyContact -> {
                Log.d(TAG, "Family contact — allowing")
                CallResponse.Builder().build()
            }
            isKnownScamNum -> {
                Log.d(TAG, "Known scam REJECTED: $phoneNumber")
                sessionManager.logRejectedCall(phoneNumber)
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipNotification(false)
                    .build()
            }
            !isInContacts || isVoip -> {
                Log.d(TAG, "Monitoring: $phoneNumber")
                sessionManager.startSession(phoneNumber, isVoip)
                val builder = CallResponse.Builder()
                    .setDisallowCall(false)
                    .setRejectCall(false)
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    builder.setSilenceCall(false)
                }
                builder.build()
            }
            else -> CallResponse.Builder().build()
        }

        respondToCallCompat(callDetails, response)
    }

    private fun respondToCallCompat(callDetails: Call.Details, response: CallResponse) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            respondToCall(callDetails, response)
        } else {
            // Using reflection for the deprecated 1-arg respondToCall method.
            // This bypasses a Kotlin compiler issue where it fails to resolve the deprecated overload
            // when a newer multi-argument overload exists.
            try {
                val method = CallScreeningService::class.java.getMethod(
                    "respondToCall",
                    CallResponse::class.java
                )
                method.invoke(this, response)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to respond to call", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "ScamCallScreeningService destroyed")
    }
}
