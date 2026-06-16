package com.scamshield.india.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

// ─── Scam Risk Level ────────────────────────────────────────────────
enum class RiskLevel(val label: String, val labelHindi: String) {
    SAFE("Safe", "सुरक्षित"),
    SUSPICIOUS("Suspicious", "संदिग्ध"),
    LIKELY_SCAM("Likely Scam", "संभावित ठगी"),
    CONFIRMED_SCAM("Confirmed Scam", "पुष्टि ठगी")
}

// ─── Scam Pattern Types ─────────────────────────────────────────────
enum class ScamPattern(val label: String, val labelHindi: String, val emoji: String) {
    KYC_BANK("KYC / Bank Fraud", "केवाईसी / बैंक धोखा", "🏦"),
    AUTHORITY("Authority Impersonation", "अधिकारी का रूप", "👮"),
    GIFT_CARD("Gift Card Scam", "गिफ्ट कार्ड ठगी", "🎁"),
    REMOTE_ACCESS("Remote Access Attack", "रिमोट एक्सेस हमला", "📱"),
    COURIER("Courier / Parcel Scam", "कूरियर घोटाला", "📦"),
    LOTTERY("Lottery / Prize Fraud", "लॉटरी धोखाधड़ी", "🎰"),
    OTP("OTP Phishing", "ओटीपी फ़िशिंग", "🔢"),
    UNKNOWN("Unknown Pattern", "अज्ञात पैटर्न", "❓")
}

// ─── Call Action taken ──────────────────────────────────────────────
enum class CallAction {
    MONITORING,   // call is being watched
    WARNED,       // overlay shown to user
    LOCKED,       // device locked, call ended
    CLEARED,      // user confirmed safe
    ENDED_NORMAL  // call ended normally
}

// ─── Real-time analysis result from LLM ─────────────────────────────
data class ScamAnalysisResult(
    val riskScore    : Int             = 0,          // 0–100
    val pattern      : ScamPattern     = ScamPattern.UNKNOWN,
    val triggerPhrases: List<String>   = emptyList(),
    val reasoning    : String          = "",
    val action       : String          = "SAFE",     // SAFE | WARN | LOCK
    val languageDetected: String       = "hi",
    val confidence   : Float           = 0f
)

// ─── Keyword hit from on-device detector ────────────────────────────
data class KeywordHit(
    val keyword    : String,
    val timestamp  : Long   = System.currentTimeMillis(),
    val language   : String = "hi",
    val category   : String = "unknown"
)

// ─── Live call state ────────────────────────────────────────────────
data class CallState(
    val phoneNumber        : String            = "",
    val callerName         : String            = "",
    val isActive           : Boolean           = false,
    val isVoip             : Boolean           = false,
    val isUnknownCaller    : Boolean           = true,
    val callStartTime      : Long              = 0L,
    val transcriptBuffer   : String            = "",
    val confidenceScore    : Int               = 0,
    val riskLevel          : RiskLevel         = RiskLevel.SAFE,
    val latestAnalysis     : ScamAnalysisResult? = null,
    val keywordHits        : List<KeywordHit>  = emptyList(),
    val action             : CallAction        = CallAction.MONITORING,
    val isMuted            : Boolean           = false,
    val isSpeakerOn        : Boolean           = false,
    val isSafe             : Boolean           = false,
    val localTranscript    : String            = "",
    val activeLocalModel   : String            = ""
)

// ─── Room Entity — stored call record ───────────────────────────────
@Entity(tableName = "call_records")
data class CallRecord(
    @PrimaryKey(autoGenerate = true)
    val id              : Long         = 0,
    val phoneNumber     : String,
    val callerName      : String       = "",
    val startTime       : Long         = System.currentTimeMillis(),
    val endTime         : Long         = 0L,
    val duration        : Long         = 0L,  // seconds
    val riskLevel       : RiskLevel    = RiskLevel.SAFE,
    val pattern         : ScamPattern  = ScamPattern.UNKNOWN,
    val confidenceScore : Int          = 0,
    val transcript      : String       = "",
    val keywordHits     : String       = "",  // JSON serialized
    val action          : CallAction   = CallAction.ENDED_NORMAL,
    val familyNotified  : Boolean      = false,
    val notes           : String       = ""
)

// ─── Family Contact ─────────────────────────────────────────────────
@Entity(tableName = "family_contacts")
data class FamilyContact(
    @PrimaryKey(autoGenerate = true)
    val id          : Long    = 0,
    val name        : String,
    val phone       : String,
    val relation    : String  = "",
    val isPrimary   : Boolean = false,
    val notifyOnWarn: Boolean = true,
    val notifyOnLock: Boolean = true
)

// ─── Scam Number DB entry ────────────────────────────────────────────
@Entity(tableName = "known_scam_numbers")
data class KnownScamNumber(
    @PrimaryKey
    val phoneNumber : String,
    val reportCount : Int    = 1,
    val pattern     : String = "",
    val addedAt     : Long   = System.currentTimeMillis(),
    val source      : String = "community"  // community | trai | manual
)

// ─── User Preferences ───────────────────────────────────────────────
data class UserPreferences(
    val shieldEnabled         : Boolean = true,
    val warnThreshold         : Int     = 60,  // 0–100
    val lockThreshold         : Int     = 80,  // 0–100
    val countdownSeconds      : Int     = 30,
    val language              : String  = "hi",
    val autoEndScamCall       : Boolean = true,
    val familyNotifyEnabled   : Boolean = true,
    val biometricEnabled      : Boolean = false,
    val onboardingCompleted   : Boolean = false,
    val elderModeEnabled      : Boolean = true,  // larger text, simpler UI
    val notifyFamilyOnWarn    : Boolean = false,
    val notifyFamilyOnLock    : Boolean = true,
    val transcriptRetentionDays: Int    = 30,
    val selectedIndicLanguages: Set<String> = setOf("hi"), // local ONNX models to load
    val modelsDownloaded     : Set<String> = emptySet()
)

// ─── Dashboard stats ─────────────────────────────────────────────────
data class DashboardStats(
    val totalCallsScanned  : Int   = 0,
    val scamsBlocked       : Int   = 0,
    val warningsShown      : Int   = 0,
    val protectionDays     : Int   = 0,
    val estimatedSaved     : Long  = 0L,  // in paise
    val lastScamAttempt    : Long? = null
)
