package com.scamshield.india.ui.util

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager

fun placeCall(context: Context, number: String) {
    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
    val uri = Uri.fromParts("tel", number, null)
    val extras = Bundle()
    try {
        telecomManager.placeCall(uri, extras)
    } catch (e: SecurityException) {
        // Handle no permission
    }
}
