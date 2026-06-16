package com.scamshield.india.api.llm

import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.scamshield.india.BuildConfig
import com.scamshield.india.data.model.ScamAnalysisResult
import com.scamshield.india.data.model.ScamPattern
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "ScamClassifier"

// ══════════════════════════════════════════════════════════════════
//  GEMINI REQUEST / RESPONSE DATA CLASSES
// ══════════════════════════════════════════════════════════════════
data class GeminiRequest(
    @SerializedName("contents")         val contents  : List<GeminiContent>,
    @SerializedName("systemInstruction") val system   : GeminiContent? = null,
    @SerializedName("generationConfig")  val genConfig: GeminiGenConfig = GeminiGenConfig()
)
data class GeminiContent(
    @SerializedName("role")  val role : String = "user",
    @SerializedName("parts") val parts: List<GeminiPart>
)
data class GeminiPart(
    @SerializedName("text") val text: String
)
data class GeminiGenConfig(
    @SerializedName("maxOutputTokens")  val maxTokens   : Int    = 300,
    @SerializedName("temperature")      val temperature : Float  = 0.1f,
    @SerializedName("responseMimeType") val mimeType    : String = "application/json"
)

// ══════════════════════════════════════════════════════════════════
//  PRODUCTION SYSTEM PROMPT (engineered for Indian scam patterns)
// ══════════════════════════════════════════════════════════════════
private val SCAM_DETECTION_SYSTEM_PROMPT = """
You are ScamShield, an AI safety system protecting elderly Indian citizens from telephone fraud.
You receive partial transcripts of ongoing phone calls in Hindi, English, or mixed Hinglish.
Your job: assess scam risk in real time and return ONLY valid JSON.

INDIAN SCAM PATTERNS TO DETECT:
1. KYC_BANK: "account band ho jayega", "KYC update karo", "OTP batao", "card details do", "SBI/HDFC se bol rahe hain"
2. AUTHORITY: "CBI/ED/police se bol raha hun", "aapke naam FIR darz hai", "giraftaar kar lenge", "case filed against you"
3. GIFT_CARD: "Amazon/Google Play gift card kharido", "card number batao", "account issue resolve hoga"
4. REMOTE_ACCESS: "AnyDesk install karo", "TeamViewer", "screen share karo", "phone access do"
5. COURIER: "parcel mein drugs mile hain", "customs duty bharo", "FedEx/DHL calling", "drugs found in your name"
6. LOTTERY: "aapne 50 lakh jeete hain", "KBC lottery", "processing fee bharo"
7. OTP: "OTP share karo", "verification ke liye OTP chahiye", "ek baar batao OTP"

HINGLISH PATTERNS (very common):
- "account BLOCK ho jayega" (account will be blocked)
- "aapko arrest kiya jayega" (you will be arrested)  
- "turant payment karo" (pay immediately)
- "gift card kharido aur number batao" (buy gift card and tell the number)

SCORING RULES:
- 0–30: Normal conversation, no scam indicators
- 31–59: One mild indicator, possibly benign
- 60–79: Clear scam pattern detected → WARN
- 80–100: Multiple indicators, definite scam → LOCK

RESPOND WITH ONLY THIS JSON STRUCTURE, NO OTHER TEXT:
{
  "risk_score": 0,
  "pattern": "UNKNOWN",
  "trigger_phrases": [],
  "language_detected": "hi",
  "reasoning": "",
  "action": "SAFE"
}

Pattern values: KYC_BANK, AUTHORITY, GIFT_CARD, REMOTE_ACCESS, COURIER, LOTTERY, OTP, UNKNOWN
Action values: SAFE, WARN, LOCK
""".trimIndent()

// ══════════════════════════════════════════════════════════════════
//  SCAM CLASSIFIER — calls Gemini 2.5 Flash-Lite
// ══════════════════════════════════════════════════════════════════
@Singleton
class ScamClassifier @Inject constructor() {

    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30,    TimeUnit.SECONDS)
        .build()

    private val JSON_MEDIA = "application/json".toMediaType()

    // Track last analysis time to rate-limit API calls
    private var lastAnalysisTime = 0L
    private val MIN_INTERVAL_MS = 15_000L  // max 4 LLM calls/minute

    // ─── Main classify function ──────────────────────────────────────
    suspend fun classify(transcript: String): ScamAnalysisResult {
        if (transcript.length < 20) return ScamAnalysisResult()

        val now = System.currentTimeMillis()
        if (now - lastAnalysisTime < MIN_INTERVAL_MS) {
            // Return cached/default if called too soon
            return ScamAnalysisResult()
        }
        lastAnalysisTime = now

        return withContext(Dispatchers.IO) {
            try {
                callGemini(transcript)
            } catch (e: Exception) {
                Log.e(TAG, "LLM classification failed: ${e.message}")
                ScamAnalysisResult()
            }
        }
    }

    // ─── Gemini 2.5 Flash-Lite API call ─────────────────────────────
    private fun callGemini(transcript: String): ScamAnalysisResult {
        val body = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    role  = "user",
                    parts = listOf(GeminiPart("Analyze this call transcript:\n\n$transcript"))
                )
            ),
            system = GeminiContent(
                role  = "model",
                parts = listOf(GeminiPart(SCAM_DETECTION_SYSTEM_PROMPT))
            )
        )

        val request = Request.Builder()
            .url("$GEMINI_BASE_URL?key=${BuildConfig.GEMINI_API_KEY}")
            .post(gson.toJson(body).toRequestBody(JSON_MEDIA))
            .build()

        val response = client.newCall(request).execute()

        if (!response.isSuccessful) {
            Log.e(TAG, "Gemini error ${response.code}: ${response.body?.string()}")
            return ScamAnalysisResult()
        }

        val rawJson = response.body?.string() ?: return ScamAnalysisResult()
        return parseGeminiResponse(rawJson)
    }

    // ─── Parse Gemini response and extract JSON ──────────────────────
    private fun parseGeminiResponse(rawJson: String): ScamAnalysisResult {
        return try {
            val geminiResponse = JSONObject(rawJson)
            val candidates    = geminiResponse.getJSONArray("candidates")
            val content       = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            // Clean up any markdown fences
            val cleanJson = content
                .replace("```json", "")
                .replace("```", "")
                .trim()

            val result = JSONObject(cleanJson)

            ScamAnalysisResult(
                riskScore     = result.optInt("risk_score", 0).coerceIn(0, 100),
                pattern       = parsePattern(result.optString("pattern", "UNKNOWN")),
                triggerPhrases = parseTriggerPhrases(result),
                reasoning     = result.optString("reasoning", ""),
                action        = result.optString("action", "SAFE"),
                languageDetected = result.optString("language_detected", "hi"),
                confidence    = result.optInt("risk_score", 0) / 100f
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse LLM response: ${e.message}\nRaw: $rawJson")
            ScamAnalysisResult()
        }
    }

    private fun parsePattern(raw: String): ScamPattern {
        return try { ScamPattern.valueOf(raw) } catch (e: Exception) { ScamPattern.UNKNOWN }
    }

    private fun parseTriggerPhrases(json: JSONObject): List<String> {
        return try {
            val arr = json.optJSONArray("trigger_phrases") ?: return emptyList()
            (0 until arr.length()).map { arr.getString(it) }
        } catch (e: Exception) { emptyList() }
    }

    companion object {
        private const val GEMINI_BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent"
    }
}
