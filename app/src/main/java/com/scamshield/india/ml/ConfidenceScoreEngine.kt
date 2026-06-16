package com.scamshield.india.ml

import com.scamshield.india.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

// ══════════════════════════════════════════════════════════════════
//  CONFIDENCE SCORE ENGINE
//  Aggregates all signals into a single 0–100 risk score
// ══════════════════════════════════════════════════════════════════
@Singleton
class ConfidenceScoreEngine @Inject constructor() {

    private var score = 0
    private val MAX_SCORE = 100

    private val _scoreFlow = MutableStateFlow(0)
    val scoreFlow: StateFlow<Int> = _scoreFlow.asStateFlow()

    private val _riskLevelFlow = MutableStateFlow(RiskLevel.SAFE)
    val riskLevelFlow: StateFlow<RiskLevel> = _riskLevelFlow.asStateFlow()

    private val scoreBreakdown = mutableMapOf<String, Int>()

    // ─── Add metadata signals (called at call start) ─────────────────
    fun addCallMetadata(
        isUnknownCaller : Boolean,
        isVoip          : Boolean,
        isAfterHours    : Boolean,
        callDurationSecs: Long = 0,
        isKnownScamNumber: Boolean = false
    ) {
        var delta = 0

        if (isKnownScamNumber) {
            delta += 40   // known scam DB match = very high signal
            scoreBreakdown["known_scam_db"] = 40
        }
        if (isUnknownCaller) {
            delta += 10
            scoreBreakdown["unknown_caller"] = 10
        }
        if (isVoip) {
            delta += 10   // most Indian scam calls are VoIP
            scoreBreakdown["voip_call"] = 10
        }
        if (isAfterHours) {
            delta += 5    // scammers prefer odd hours
            scoreBreakdown["after_hours"] = 5
        }
        if (callDurationSecs > 300) {
            delta += 5    // long manipulation calls
            scoreBreakdown["long_duration"] = 5
        }

        addScore(delta, "metadata")
    }

    // ─── Add keyword hit (Layer 1 — instant) ─────────────────────────
    fun addKeywordHit(keyword: KeywordHit) {
        val weight = when (keyword.category) {
            "remote"    -> 30   // AnyDesk / TeamViewer = very high risk
            "authority" -> 25   // CBI / ED impersonation
            "payment"   -> 25   // gift cards / transfer
            "secrecy"   -> 20   // "don't tell anyone"
            "identity"  -> 25   // OTP / Aadhaar
            "bank"      -> 20   // KYC / account blocked
            "courier"   -> 20   // drugs in parcel
            "lottery"   -> 18   // won prize
            "urgency"   -> 12   // time pressure
            else        -> 15
        }
        scoreBreakdown["keyword_${keyword.keyword}"] = weight
        addScore(weight, "keyword_${keyword.category}")
    }

    // ─── Add LLM analysis result (Layer 2 — cloud) ───────────────────
    fun addLLMResult(riskScore: Int) {
        val delta = when {
            riskScore >= 80 -> 40
            riskScore >= 60 -> 25
            riskScore >= 40 -> 15
            else            -> 0
        }
        if (delta > 0) {
            scoreBreakdown["llm_score_$riskScore"] = delta
            addScore(delta, "llm")
        }
    }

    // ─── Internal score update ───────────────────────────────────────
    private fun addScore(delta: Int, source: String) {
        score = minOf(score + delta, MAX_SCORE)
        _scoreFlow.value = score
        _riskLevelFlow.value = scoreToRiskLevel(score)
    }

    // ─── Convert score to risk level ─────────────────────────────────
    fun scoreToRiskLevel(s: Int): RiskLevel = when {
        s >= 80 -> RiskLevel.CONFIRMED_SCAM
        s >= 60 -> RiskLevel.LIKELY_SCAM
        s >= 25 -> RiskLevel.SUSPICIOUS // Lowered from 30 for NASA-level sensitivity
        else    -> RiskLevel.SAFE
    }

    // ─── Get required action for current score ────────────────────────
    fun getRequiredAction(warnThreshold: Int = 60, lockThreshold: Int = 80): CallAction {
        return when {
            score >= lockThreshold -> CallAction.LOCKED
            score >= warnThreshold -> CallAction.WARNED
            else                   -> CallAction.MONITORING
        }
    }

    // ─── Reset for new call ──────────────────────────────────────────
    fun reset() {
        score = 0
        scoreBreakdown.clear()
        _scoreFlow.value = 0
        _riskLevelFlow.value = RiskLevel.SAFE
    }

    // ─── Score breakdown for debug/display ───────────────────────────
    fun getBreakdown(): Map<String, Int> = scoreBreakdown.toMap()

    val currentScore: Int get() = score
    val currentRiskLevel: RiskLevel get() = scoreToRiskLevel(score)
}
