package com.scamshield.india.service

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.scamshield.india.data.local.FamilyContactDao
import com.scamshield.india.data.local.KnownScamNumberDao
import com.scamshield.india.data.model.UserPreferences
import com.scamshield.india.ui.viewmodel.SettingsViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "SessionManager"

@Singleton
class ScamSessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val knownScamDao: KnownScamNumberDao,
    private val familyContactDao: FamilyContactDao,
    private val dataStore: DataStore<Preferences>
) {
    private var activePhone: String = ""
    private var sessionActive = false

    fun startSession(phone: String, isVoip: Boolean) {
        activePhone   = phone
        sessionActive = true
        Log.d(TAG, "Session started: $phone (voip=$isVoip)")
    }

    fun endSession() {
        sessionActive = false
        activePhone   = ""
    }

    fun logRejectedCall(phone: String) {
        Log.d(TAG, "Rejected known scam: $phone")
    }

    suspend fun isKnownScamNumber(phone: String): Boolean {
        val cleaned = cleanPhone(phone)
        return knownScamDao.getByPhone(cleaned) != null
    }

    fun isInContacts(phone: String): Boolean {
        val cleaned = cleanPhone(phone)
        return try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val cursor: Cursor? = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?",
                arrayOf("%${cleaned.takeLast(7)}%"),
                null
            )
            val found = (cursor?.count ?: 0) > 0
            cursor?.close()
            found
        } catch (e: Exception) {
            false
        }
    }

    suspend fun isFamilyContact(phone: String): Boolean {
        val contacts = familyContactDao.getLockNotifyContacts()
        val cleaned = cleanPhone(phone)
        return contacts.any { cleanPhone(it.phone) == cleaned }
    }

    fun isUnknownCaller(phone: String): Boolean = !isInContacts(phone)

    suspend fun getUserPreferences(): UserPreferences = dataStore.data.map { prefs ->
        UserPreferences(
            shieldEnabled = prefs[SettingsViewModel.KEY_SHIELD_ENABLED] ?: true,
            language = prefs[SettingsViewModel.KEY_LANGUAGE] ?: "hi",
            selectedIndicLanguages = prefs[SettingsViewModel.KEY_INDIC_LANGS] ?: setOf("hi")
        )
    }.first()

    fun getContactName(phone: String): String? {
        return try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(phone)
            )
            val cursor = context.contentResolver.query(
                uri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null, null, null
            )
            cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(it.getColumnIndexOrThrow(ContactsContract.PhoneLookup.DISPLAY_NAME))
                } else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun cleanPhone(phone: String): String =
        phone.replace(Regex("[^\\d+]"), "")
}
