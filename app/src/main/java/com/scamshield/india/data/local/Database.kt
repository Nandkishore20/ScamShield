package com.scamshield.india.data.local

import androidx.room.*
import com.scamshield.india.data.model.*
import kotlinx.coroutines.flow.Flow

// ══════════════════════════════════════════════════════════════════
//  CALL RECORDS DAO
// ══════════════════════════════════════════════════════════════════
@Dao
interface CallRecordDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: CallRecord): Long

    @Update
    suspend fun update(record: CallRecord)

    @Delete
    suspend fun delete(record: CallRecord)

    @Query("SELECT * FROM call_records ORDER BY startTime DESC")
    fun getAllRecords(): Flow<List<CallRecord>>

    @Query("SELECT * FROM call_records WHERE riskLevel != 'SAFE' ORDER BY startTime DESC LIMIT 50")
    fun getThreatRecords(): Flow<List<CallRecord>>

    @Query("SELECT * FROM call_records WHERE id = :id")
    suspend fun getRecordById(id: Long): CallRecord?

    @Query("SELECT * FROM call_records WHERE phoneNumber = :phone ORDER BY startTime DESC LIMIT 5")
    suspend fun getRecordsByPhone(phone: String): List<CallRecord>

    @Query("SELECT COUNT(*) FROM call_records")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_records WHERE riskLevel IN ('LIKELY_SCAM','CONFIRMED_SCAM')")
    fun getScamCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_records WHERE action = 'LOCKED'")
    fun getBlockedCount(): Flow<Int>

    @Query("SELECT MAX(startTime) FROM call_records WHERE riskLevel IN ('LIKELY_SCAM','CONFIRMED_SCAM')")
    suspend fun getLastScamTime(): Long?

    @Query("DELETE FROM call_records WHERE startTime < :cutoff")
    suspend fun deleteOlderThan(cutoff: Long)

    @Query("SELECT * FROM call_records ORDER BY startTime DESC LIMIT :limit")
    fun getRecentRecords(limit: Int = 20): Flow<List<CallRecord>>
}

// ══════════════════════════════════════════════════════════════════
//  FAMILY CONTACTS DAO
// ══════════════════════════════════════════════════════════════════
@Dao
interface FamilyContactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: FamilyContact): Long

    @Update
    suspend fun update(contact: FamilyContact)

    @Delete
    suspend fun delete(contact: FamilyContact)

    @Query("SELECT * FROM family_contacts ORDER BY isPrimary DESC, name ASC")
    fun getAllContacts(): Flow<List<FamilyContact>>

    @Query("SELECT * FROM family_contacts WHERE isPrimary = 1 LIMIT 1")
    suspend fun getPrimaryContact(): FamilyContact?

    @Query("SELECT * FROM family_contacts WHERE notifyOnLock = 1")
    suspend fun getLockNotifyContacts(): List<FamilyContact>

    @Query("SELECT * FROM family_contacts WHERE notifyOnWarn = 1")
    suspend fun getWarnNotifyContacts(): List<FamilyContact>
}

// ══════════════════════════════════════════════════════════════════
//  KNOWN SCAM NUMBERS DAO
// ══════════════════════════════════════════════════════════════════
@Dao
interface KnownScamNumberDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(number: KnownScamNumber)

    @Query("SELECT * FROM known_scam_numbers WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getByPhone(phone: String): KnownScamNumber?

    @Query("SELECT COUNT(*) FROM known_scam_numbers")
    suspend fun getCount(): Int

    @Query("UPDATE known_scam_numbers SET reportCount = reportCount + 1 WHERE phoneNumber = :phone")
    suspend fun incrementReportCount(phone: String)

    @Query("SELECT * FROM known_scam_numbers ORDER BY reportCount DESC LIMIT 100")
    fun getTopScamNumbers(): Flow<List<KnownScamNumber>>
}

// ══════════════════════════════════════════════════════════════════
//  ROOM CONVERTERS
// ══════════════════════════════════════════════════════════════════
class Converters {
    @TypeConverter fun fromRiskLevel(v: RiskLevel): String = v.name
    @TypeConverter fun toRiskLevel(v: String): RiskLevel = RiskLevel.valueOf(v)
    @TypeConverter fun fromScamPattern(v: ScamPattern): String = v.name
    @TypeConverter fun toScamPattern(v: String): ScamPattern = ScamPattern.valueOf(v)
    @TypeConverter fun fromCallAction(v: CallAction): String = v.name
    @TypeConverter fun toCallAction(v: String): CallAction = CallAction.valueOf(v)
}

// ══════════════════════════════════════════════════════════════════
//  ROOM DATABASE
// ══════════════════════════════════════════════════════════════════
@Database(
    entities = [CallRecord::class, FamilyContact::class, KnownScamNumber::class],
    version  = 1,
    exportSchema = false   // set true + schemaLocation in build.gradle when you want migration history
)
@TypeConverters(Converters::class)
abstract class ScamShieldDatabase : RoomDatabase() {
    abstract fun callRecordDao(): CallRecordDao
    abstract fun familyContactDao(): FamilyContactDao
    abstract fun knownScamNumberDao(): KnownScamNumberDao
}
