package com.scamshield.india.ml

import android.content.Context
import android.util.Log
import com.scamshield.india.data.model.KeywordHit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "KeywordSpotter"

// ══════════════════════════════════════════════════════════════════
//  KEYWORD CATEGORY
// ══════════════════════════════════════════════════════════════════
data class ScamKeyword(
    val term     : String,
    val category : String,
    val language : String,   // "hi", "en", "hinglish"
    val weight   : Int = 15  // confidence score contribution
)

// ══════════════════════════════════════════════════════════════════
//  COMPREHENSIVE SCAM KEYWORD DATABASE
//  40+ keywords covering all Indian scam patterns
// ══════════════════════════════════════════════════════════════════
val SCAM_KEYWORDS: List<ScamKeyword> = listOf(

    // ── KYC / Bank ────────────────────────────────────────────────
    ScamKeyword("OTP", "identity", "en", 20),
    ScamKeyword("O T P", "identity", "en", 20),
    ScamKeyword("ओटीपी", "identity", "hi", 20),
    ScamKeyword("OTP batao", "identity", "hinglish", 25),
    ScamKeyword("code batao", "identity", "hinglish", 22),
    ScamKeyword("password", "identity", "en", 15),
    ScamKeyword("aadhaar", "identity", "en", 15),
    ScamKeyword("आधार", "identity", "hi", 15),
    ScamKeyword("pan card", "identity", "en", 15),
    ScamKeyword("account number", "identity", "en", 18),
    ScamKeyword("card details", "identity", "en", 20),
    ScamKeyword("cvv", "identity", "en", 25),
    ScamKeyword("kyc update", "bank", "en", 20),
    ScamKeyword("account band", "bank", "hinglish", 22),
    ScamKeyword("account block", "bank", "hinglish", 22),
    ScamKeyword("blocked", "bank", "en", 12),
    ScamKeyword("band ho jayega", "bank", "hinglish", 22),
    ScamKeyword("SBI calling", "bank", "hinglish", 18),
    ScamKeyword("HDFC calling", "bank", "hinglish", 18),
    ScamKeyword("RBI officer", "bank", "en", 25),
    ScamKeyword("आरबीआई", "bank", "hi", 25),

    // ── Authority / Police ────────────────────────────────────────
    ScamKeyword("CBI", "authority", "en", 25),
    ScamKeyword("सीबीआई", "authority", "hi", 25),
    ScamKeyword("ED officer", "authority", "en", 25),
    ScamKeyword("MHA", "authority", "en", 28),
    ScamKeyword("Home Ministry", "authority", "en", 30),
    ScamKeyword("गृह मंत्रालय", "authority", "hi", 30),
    ScamKeyword("Cyber Cell", "authority", "en", 25),
    ScamKeyword("Crime Branch", "authority", "en", 25),
    ScamKeyword("Delhi Police", "authority", "en", 22),
    ScamKeyword("arrest", "authority", "en", 22),
    ScamKeyword("warrant", "authority", "en", 22),
    ScamKeyword("FIR", "authority", "en", 20),
    ScamKeyword("giraftaar", "authority", "hinglish", 25),
    ScamKeyword("case filed", "authority", "en", 20),
    ScamKeyword("police station", "authority", "en", 15),

    // ── Utilities / Services ──────────────────────────────────────
    ScamKeyword("Electricity bill", "utility", "en", 20),
    ScamKeyword("bijli bill", "utility", "hinglish", 22),
    ScamKeyword("connection cut", "utility", "hinglish", 25),
    ScamKeyword("WhatsApp", "tech", "en", 10),
    ScamKeyword("update app", "tech", "en", 15),
    ScamKeyword("drugs found", "courier", "en", 25),
    ScamKeyword("parcel mein", "courier", "hinglish", 22),
    ScamKeyword("customs duty", "courier", "en", 20),
    ScamKeyword("FedEx", "courier", "en", 18),

    // ── Gift Card / Payment ───────────────────────────────────────
    ScamKeyword("gift card", "payment", "en", 25),
    ScamKeyword("Google Play card", "payment", "en", 25),
    ScamKeyword("Amazon gift", "payment", "en", 25),
    ScamKeyword("card number batao", "payment", "hinglish", 25),
    ScamKeyword("transfer karo", "payment", "hinglish", 20),
    ScamKeyword("abhi bhejo", "payment", "hinglish", 18),
    ScamKeyword("turant payment", "payment", "hinglish", 22),
    ScamKeyword("Google Pay karo", "payment", "hinglish", 20),

    // ── Remote Access ─────────────────────────────────────────────
    ScamKeyword("AnyDesk", "remote", "en", 30),
    ScamKeyword("TeamViewer", "remote", "en", 30),
    ScamKeyword("install karo", "remote", "hinglish", 18),
    ScamKeyword("screen share", "remote", "en", 28),
    ScamKeyword("remote access", "remote", "en", 28),
    ScamKeyword("phone access", "remote", "en", 25),

    // ── Lottery / Prize ───────────────────────────────────────────
    ScamKeyword("lottery", "lottery", "en", 22),
    ScamKeyword("50 lakh", "lottery", "hinglish", 25),
    ScamKeyword("prize money", "lottery", "en", 22),
    ScamKeyword("KBC winner", "lottery", "hinglish", 25),
    ScamKeyword("processing fee", "lottery", "en", 20),
    ScamKeyword("jeete hain", "lottery", "hinglish", 20),

    // ── Fear / Urgency ────────────────────────────────────────────
    ScamKeyword("immediately", "urgency", "en", 10),
    ScamKeyword("turant", "urgency", "hinglish", 12),
    ScamKeyword("abhi abhi", "urgency", "hinglish", 12),
    ScamKeyword("don't tell anyone", "secrecy", "en", 20),
    ScamKeyword("kisi ko mat batana", "secrecy", "hinglish", 22),
    ScamKeyword("secret", "secrecy", "en", 15)
)

// ══════════════════════════════════════════════════════════════════
//  ON-DEVICE KEYWORD SPOTTER
//  Uses text matching on partial transcript (Vosk provides this)
//  Responds in <300ms, fully offline
// ══════════════════════════════════════════════════════════════════
@Singleton
class KeywordSpotter @Inject constructor() {

    private val _hits = MutableSharedFlow<KeywordHit>(extraBufferCapacity = 50)
    val hitFlow: Flow<KeywordHit> = _hits.asSharedFlow()

    // Tracks already-hit keywords to avoid double-counting
    private val hitKeywords = mutableSetOf<String>()

    // ─── Scan a text chunk for scam keywords ────────────────────────
    fun scan(text: String): List<KeywordHit> {
        val lower = text.lowercase()
        val newHits = mutableListOf<KeywordHit>()

        for (keyword in SCAM_KEYWORDS) {
            val term = keyword.term.lowercase()
            // Only count each keyword once per call session
            if (term !in hitKeywords && lower.contains(term)) {
                hitKeywords.add(term)
                val hit = KeywordHit(
                    keyword  = keyword.term,
                    language = keyword.language,
                    category = keyword.category
                )
                newHits.add(hit)
                _hits.tryEmit(hit)
                Log.d(TAG, "🚨 Keyword hit: [${keyword.category}] '${keyword.term}'")
            }
        }
        return newHits
    }

    // ─── Reset for new call ──────────────────────────────────────────
    fun reset() {
        hitKeywords.clear()
    }

    // ─── Get all keywords for display ───────────────────────────────
    fun getKeywordsByCategory(): Map<String, List<ScamKeyword>> {
        return SCAM_KEYWORDS.groupBy { it.category }
    }
}
