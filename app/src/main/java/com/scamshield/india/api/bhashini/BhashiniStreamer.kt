package com.scamshield.india.api.bhashini

import android.util.Log
import com.scamshield.india.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import okhttp3.*
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "BhashiniStreamer"

// ══════════════════════════════════════════════════════════════════
//  BHASHINI TRANSCRIPT RESULT
// ══════════════════════════════════════════════════════════════════
data class TranscriptChunk(
    val text        : String,
    val isFinal     : Boolean,
    val language    : String,
    val timestamp   : Long = System.currentTimeMillis()
)

// ══════════════════════════════════════════════════════════════════
//  BHASHINI WEBSOCKET STREAMER
// ══════════════════════════════════════════════════════════════════
@Singleton
class BhashiniStreamer @Inject constructor() {

    private val userId  = BuildConfig.BHASHINI_USER_ID
    private val apiKey  = BuildConfig.BHASHINI_API_KEY

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0,  TimeUnit.MILLISECONDS) // no read timeout for streaming
        .build()

    private var webSocket: WebSocket? = null
    private var isConnected = false
    private var currentLanguage = "hi"

    private val _transcriptFlow = MutableSharedFlow<TranscriptChunk>(
        extraBufferCapacity = 50
    )
    val transcriptFlow: Flow<TranscriptChunk> = _transcriptFlow.asSharedFlow()

    private val _connectionStatus = MutableSharedFlow<Boolean>(replay = 1)
    val connectionStatus: Flow<Boolean> = _connectionStatus.asSharedFlow()

    // Rolling transcript buffer — last 60 seconds of speech
    private val transcriptBuffer = StringBuilder()
    val fullTranscript: String get() = transcriptBuffer.toString()

    // ─── Connect to Bhashini ASR ────────────────────────────────────
    fun connect(language: String = "hi") {
        if (isConnected) disconnect()
        currentLanguage = language

        val request = Request.Builder()
            .url(BHASHINI_WSS_URL)
            .addHeader("userID",     userId)
            .addHeader("ulcaApiKey", apiKey)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(ws: WebSocket, response: Response) {
                Log.d(TAG, "Bhashini WebSocket connected ✓")
                isConnected = true
                _connectionStatus.tryEmit(true)
                // Send ASR config frame immediately after connection
                ws.send(buildConfigJson(language, sampleRate = 16000))
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleTranscriptMessage(text)
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "Bhashini WebSocket error: ${t.message}")
                isConnected = false
                _connectionStatus.tryEmit(false)
                // Attempt reconnect after 3 seconds
                CoroutineScope(Dispatchers.IO).launch {
                    kotlinx.coroutines.delay(3000)
                    if (!isConnected) connect(currentLanguage)
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "Bhashini WebSocket closed: $reason")
                isConnected = false
                _connectionStatus.tryEmit(false)
            }
        })
    }

    // ─── Send PCM audio chunk ────────────────────────────────────────
    fun sendAudio(pcmData: ShortArray) {
        if (!isConnected || webSocket == null) return
        try {
            val buffer = ByteBuffer.allocate(pcmData.size * 2)
            pcmData.forEach { buffer.putShort(it) }
            webSocket?.send(buffer.array().toByteString())
        } catch (e: Exception) {
            Log.e(TAG, "Error sending audio: ${e.message}")
        }
    }

    // ─── Disconnect ──────────────────────────────────────────────────
    fun disconnect() {
        webSocket?.close(1000, "Call ended")
        webSocket = null
        isConnected = false
    }

    // ─── Clear buffer ────────────────────────────────────────────────
    fun clearBuffer() {
        transcriptBuffer.clear()
    }

    // ─── Parse incoming transcript message ───────────────────────────
    private fun handleTranscriptMessage(text: String) {
        try {
            val json = JSONObject(text)

            // Bhashini response format:
            // { "transcript": "...", "isFinal": true/false, "language": "hi" }
            val transcript = json.optString("transcript", "").trim()
            val isFinal    = json.optBoolean("isFinal", false)
            val lang       = json.optString("language", currentLanguage)

            if (transcript.isNotEmpty()) {
                if (isFinal) {
                    transcriptBuffer.append(transcript).append(" ")
                    Log.d(TAG, "Final transcript: $transcript")
                }
                _transcriptFlow.tryEmit(
                    TranscriptChunk(transcript, isFinal, lang)
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing transcript: ${e.message}")
        }
    }

    // ─── Build ASR config JSON ───────────────────────────────────────
    private fun buildConfigJson(language: String, sampleRate: Int): String {
        return JSONObject().apply {
            put("config", JSONObject().apply {
                put("language",       JSONObject().apply { put("sourceLanguage", language) })
                put("audioFormat",    "pcm")
                put("samplingRate",   sampleRate)
                put("encoding",       "pcm16bit")
                put("channel",        "mono")
                put("postProcessors", arrayOf("itn"))  // inverse text normalisation
            })
        }.toString()
    }

    companion object {
        private const val BHASHINI_WSS_URL =
            "wss://asr-api.bhashini.gov.in/v1/asr"
    }
}

// ══════════════════════════════════════════════════════════════════
//  BHASHINI LANGUAGE DETECTOR
// ══════════════════════════════════════════════════════════════════
class BhashiniLanguageDetector @Inject constructor() {

    // Map of state → primary language code for auto-selection
    // Falls back to Hindi if undetected
    private val languageMap = mapOf(
        "tamil_nadu"      to "ta",
        "telangana"       to "te",
        "andhra_pradesh"  to "te",
        "west_bengal"     to "bn",
        "maharashtra"     to "mr",
        "karnataka"       to "kn",
        "kerala"          to "ml",
        "gujarat"         to "gu",
        "punjab"          to "pa",
        "odisha"          to "or"
    )

    // Detect language from first few seconds of audio
    // In production: call Bhashini Language Identification API
    // For MVP: uses configured user preference
    fun detectLanguage(userPreference: String): String {
        return userPreference.ifBlank { "hi" }
    }

    fun getLanguageLabel(code: String): String = when (code) {
        "hi" -> "Hindi"
        "ta" -> "Tamil"
        "te" -> "Telugu"
        "bn" -> "Bengali"
        "mr" -> "Marathi"
        "kn" -> "Kannada"
        "ml" -> "Malayalam"
        "gu" -> "Gujarati"
        "pa" -> "Punjabi"
        "or" -> "Odia"
        else -> "Hindi"
    }
}
