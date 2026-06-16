package com.scamshield.india.data.repository

import android.util.Log
import com.scamshield.india.data.local.*
import com.scamshield.india.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ScamRepository"

@Singleton
class ScamRepository @Inject constructor(
    private val callRecordDao     : CallRecordDao,
    private val familyContactDao  : FamilyContactDao,
    private val knownScamNumberDao: KnownScamNumberDao
) {

    // ── Call Records ──────────────────────────────────────────────

    fun getAllCallRecords(): Flow<List<CallRecord>> =
        callRecordDao.getAllRecords()

    fun getRecentCallRecords(limit: Int = 20): Flow<List<CallRecord>> =
        callRecordDao.getRecentRecords(limit)

    fun getThreatCallRecords(): Flow<List<CallRecord>> =
        callRecordDao.getThreatRecords()

    suspend fun saveCallRecord(record: CallRecord): Long =
        withContext(Dispatchers.IO) {
            callRecordDao.insert(record).also {
                Log.d(TAG, "Saved call record id=$it phone=${record.phoneNumber}")
            }
        }

    suspend fun updateCallRecord(record: CallRecord) =
        withContext(Dispatchers.IO) { callRecordDao.update(record) }

    suspend fun getCallRecord(id: Long): CallRecord? =
        withContext(Dispatchers.IO) { callRecordDao.getRecordById(id) }

    suspend fun getCallsByPhone(phone: String): List<CallRecord> =
        withContext(Dispatchers.IO) { callRecordDao.getRecordsByPhone(phone) }

    suspend fun purgeOldTranscripts(retentionDays: Int) =
        withContext(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() - (retentionDays * 24 * 60 * 60 * 1000L)
            callRecordDao.deleteOlderThan(cutoff)
            Log.d(TAG, "Purged records older than $retentionDays days")
        }

    // ── Family Contacts ───────────────────────────────────────────

    fun getAllFamilyContacts(): Flow<List<FamilyContact>> =
        familyContactDao.getAllContacts()

    suspend fun addFamilyContact(contact: FamilyContact): Long =
        withContext(Dispatchers.IO) { familyContactDao.insert(contact) }

    suspend fun updateFamilyContact(contact: FamilyContact) =
        withContext(Dispatchers.IO) { familyContactDao.update(contact) }

    suspend fun deleteFamilyContact(contact: FamilyContact) =
        withContext(Dispatchers.IO) { familyContactDao.delete(contact) }

    suspend fun getPrimaryContact(): FamilyContact? =
        withContext(Dispatchers.IO) { familyContactDao.getPrimaryContact() }

    suspend fun getContactsForLockAlert(): List<FamilyContact> =
        withContext(Dispatchers.IO) { familyContactDao.getLockNotifyContacts() }

    suspend fun getContactsForWarnAlert(): List<FamilyContact> =
        withContext(Dispatchers.IO) { familyContactDao.getWarnNotifyContacts() }

    // ── Known Scam Numbers ────────────────────────────────────────

    suspend fun isKnownScamNumber(phone: String): Boolean =
        withContext(Dispatchers.IO) { knownScamNumberDao.getByPhone(phone) != null }

    suspend fun reportScamNumber(phone: String, pattern: String = "", source: String = "user") =
        withContext(Dispatchers.IO) {
            val existing = knownScamNumberDao.getByPhone(phone)
            if (existing != null) {
                knownScamNumberDao.incrementReportCount(phone)
            } else {
                knownScamNumberDao.insert(
                    KnownScamNumber(phoneNumber = phone, pattern = pattern, source = source)
                )
            }
            Log.d(TAG, "Scam number reported: $phone")
        }

    fun getTopScamNumbers(): Flow<List<KnownScamNumber>> =
        knownScamNumberDao.getTopScamNumbers()

    // ── Dashboard Stats ───────────────────────────────────────────

    fun getTotalCallCount(): Flow<Int>   = callRecordDao.getTotalCount()
    fun getScamCount(): Flow<Int>        = callRecordDao.getScamCount()
    fun getBlockedCount(): Flow<Int>     = callRecordDao.getBlockedCount()

    suspend fun getLastScamTime(): Long? =
        withContext(Dispatchers.IO) { callRecordDao.getLastScamTime() }
}
