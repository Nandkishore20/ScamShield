package com.scamshield.india.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Binder
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.scamshield.india.R
import com.scamshield.india.ScamShieldApp
import com.scamshield.india.api.bhashini.BhashiniStreamer
import com.scamshield.india.api.llm.ScamClassifier
import com.scamshield.india.data.CallManager
import com.scamshield.india.data.model.*
import com.scamshield.india.data.repository.ScamRepository
import com.scamshield.india.ml.ConfidenceScoreEngine
import com.scamshield.india.ml.IndicAsrManager
import com.scamshield.india.ml.KeywordSpotter
import com.scamshield.india.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

private const val TAG          = "AudioCapture"
private const val SAMPLE_RATE  = 16000  // 16kHz — required by Bhashini
private const val CHANNEL_IN   = AudioFormat.CHANNEL_IN_MONO
private const val ENCODING     = AudioFormat.ENCODING_PCM_16BIT
private const val NOTIF_ID     = 1001

@AndroidEntryPoint
class AudioCaptureService : Service() {

    @Inject lateinit var bhashiniStreamer   : BhashiniStreamer
    @Inject lateinit var indicAsrManager    : IndicAsrManager
    @Inject lateinit var keywordSpotter    : KeywordSpotter
    @Inject lateinit var scoreEngine       : ConfidenceScoreEngine
    @Inject lateinit var scamClassifier    : ScamClassifier
    @Inject lateinit var sessionManager    : ScamSessionManager
    @Inject lateinit var familyNotifier    : FamilyNotifier
    @Inject lateinit var overlayManager    : WarningOverlayManager
    @Inject lateinit var callManager       : CallManager
    @Inject lateinit var repository        : ScamRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var audioRecord: AudioRecord? = null
    private var isCapturing = false

    // State flows for UI
    private val _callState = MutableStateFlow(CallState())
    val callState: StateFlow<CallState> = _callState.asStateFlow()

    private fun updateState(update: (CallState) -> CallState) {
        val newState = update(_callState.value)
        _callState.value = newState
        callManager.updateCallState(newState)
    }

    inner class LocalBinder : Binder() {
        fun getService() = this@AudioCaptureService
    }
    private val binder = LocalBinder()
    override fun onBind(intent: Intent?): IBinder = binder

    // ─── Service start ───────────────────────────────────────────────
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startCapture(
                phone  = intent.getStringExtra(EXTRA_PHONE)  ?: "",
                isVoip = intent.getBooleanExtra(EXTRA_VOIP, false),
                lang   = intent.getStringExtra(EXTRA_LANG)   ?: "hi"
            )
            ACTION_STOP  -> stopCapture()
            ACTION_LOCK  -> triggerDeviceLock()
        }
        return START_STICKY
    }

    // ─── Start audio capture ─────────────────────────────────────────
    private fun startCapture(phone: String, isVoip: Boolean, lang: String) {
        if (isCapturing) return
        isCapturing = true

        // Show persistent notification
        startForeground(NOTIF_ID, buildNotification("Monitoring call..."))

        // Reset score engine for new call
        scoreEngine.reset()
        keywordSpotter.reset()

        // Add call metadata signal
        val isAfterHours = isAfterHours()
        val isUnknown    = sessionManager.isUnknownCaller(phone)

        updateState {
            CallState(
                phoneNumber = phone,
                isVoip = isVoip,
                isUnknownCaller = isUnknown,
                callStartTime = System.currentTimeMillis()
            )
        }

        scoreEngine.addCallMetadata(
            isUnknownCaller  = isUnknown,
            isVoip           = isVoip,
            isAfterHours     = isAfterHours
        )

        // Connect Bhashini STT
        bhashiniStreamer.connect(lang)

        // Load local Indic ASR models for Layer 1
        serviceScope.launch {
            val prefs = sessionManager.getUserPreferences()
            indicAsrManager.loadModels(prefs.selectedIndicLanguages)
        }

        // Launch coroutine jobs
        serviceScope.launch { collectTranscripts() }
        serviceScope.launch { collectLocalTranscripts() }
        serviceScope.launch { collectKeywordHits() }
        serviceScope.launch { collectScoreUpdates() }
        serviceScope.launch { captureAudioLoop() }
        serviceScope.launch { collectActiveModel() }
    }

    private suspend fun collectActiveModel() {
        indicAsrManager.activeModel.collect { model ->
            updateState { it.copy(activeLocalModel = model) }
        }
    }

    // ─── Collect local ASR transcripts ───────────────────────────────
    private suspend fun collectLocalTranscripts() {
        indicAsrManager.transcriptFlow.collect { text ->
            Log.d(TAG, "Local Layer 1 ASR: $text")
            
            // Immediate real-time UI update
            updateState { it.copy(localTranscript = text) }

            // Immediate keyword scan on local transcript
            // NASA-Grade: Process every chunk for instant detection
            val hits = keywordSpotter.scan(text)
            if (hits.isNotEmpty()) {
                Log.d(TAG, "🚨 Local Keyword Hits: ${hits.map { it.keyword }}")
                
                // Instantly update score engine
                hits.forEach { scoreEngine.addKeywordHit(it) }
                
                // Force an immediate UI state update to show keywords
                updateState { s ->
                    val combinedHits = (s.keywordHits + hits).distinctBy { it.keyword }
                    s.copy(keywordHits = combinedHits)
                }
                
                // Trigger Layer 2 analysis for deeper reasoning
                runLLMClassification(bhashiniStreamer.fullTranscript + "\nLocal AI detected: " + text)
            }
        }
    }

    // ─── Main audio capture loop ─────────────────────────────────────
    private suspend fun captureAudioLoop() = withContext(Dispatchers.IO) {
        val minBufSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_IN, ENCODING)
        val bufSize    = maxOf(minBufSize, 3200)  // 100ms at 16kHz

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            SAMPLE_RATE, CHANNEL_IN, ENCODING, bufSize
        )

        if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord failed to initialize")
            return@withContext
        }

        audioRecord?.startRecording()
        Log.d(TAG, "🎙️ Audio capture started")

        val buffer = ShortArray(bufSize / 2)
        while (isCapturing && isActive) {
            val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
            if (read > 0) {
                val currentData = buffer.copyOf(read)

                // Layer 1: Local High-Accuracy Indic ASR (Vosk)
                if (indicAsrManager.isReady()) {
                    serviceScope.launch { 
                        try {
                            indicAsrManager.processAudio(currentData) 
                        } catch (e: Exception) {
                            Log.e(TAG, "Layer 1 processing crash prevented", e)
                        }
                    }
                }

                // Layer 2: send to Bhashini for full STT
                bhashiniStreamer.sendAudio(currentData)
            }
        }
    }

    // ─── Collect and process transcript chunks ───────────────────────
    private suspend fun collectTranscripts() {
        bhashiniStreamer.transcriptFlow.collect { chunk ->
            if (chunk.isFinal) {
                // Keyword scan on transcript text
                val hits = keywordSpotter.scan(chunk.text)

                // Update call state
                updateState { it.copy(
                    transcriptBuffer = bhashiniStreamer.fullTranscript
                )}

                // Run LLM classification every 20 seconds or on keyword hit
                if (hits.isNotEmpty() || shouldRunLLM()) {
                    runLLMClassification(bhashiniStreamer.fullTranscript)
                }
            }
        }
    }

    // ─── Collect keyword hits ────────────────────────────────────────
    private suspend fun collectKeywordHits() {
        keywordSpotter.hitFlow.collect { hit ->
            Log.d(TAG, "Keyword detected: ${hit.keyword}")
            scoreEngine.addKeywordHit(hit)

            updateState { it.copy(
                keywordHits = it.keywordHits + hit
            )}

            // Immediately show yellow warning banner
            overlayManager.showKeywordBanner(hit.keyword)

            // Update notification
            updateNotification("⚠️ Suspicious keyword: ${hit.keyword}")
        }
    }

    // ─── Collect score updates and trigger actions ───────────────────
    private suspend fun collectScoreUpdates() {
        scoreEngine.scoreFlow.collect { score ->
            val riskLevel = scoreEngine.scoreToRiskLevel(score)
            
            updateState { it.copy(
                confidenceScore = score,
                riskLevel       = riskLevel
            )}

            val current = _callState.value

            when {
                score >= 80 -> {
                    // CONFIRMED SCAM — lock device
                    Log.w(TAG, "🔴 SCAM CONFIRMED (score=$score) — triggering lockdown")
                    triggerLockdown(current)
                }
                score >= 60 -> {
                    // LIKELY SCAM — show warning overlay
                    Log.w(TAG, "🟡 LIKELY SCAM (score=$score) — showing warning")
                    showWarningOverlay(current)
                }
            }
        }
    }

    // ─── Run LLM classification ──────────────────────────────────────
    private suspend fun runLLMClassification(transcript: String) {
        try {
            val result = scamClassifier.classify(transcript)
            if (result.riskScore > 0) {
                scoreEngine.addLLMResult(result.riskScore)
                _callState.value = _callState.value.copy(latestAnalysis = result)
                Log.d(TAG, "LLM: score=${result.riskScore} pattern=${result.pattern} action=${result.action}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "LLM classification error: ${e.message}")
        }
    }

    // ─── Show full-screen warning overlay ───────────────────────────
    private fun showWarningOverlay(state: CallState) {
        if (_callState.value.action == CallAction.WARNED) return
        _callState.value = _callState.value.copy(action = CallAction.WARNED)
        overlayManager.showFullWarning(
            scamType    = state.latestAnalysis?.pattern?.label ?: "Suspicious Call",
            riskScore   = state.confidenceScore,
            onOverride  = { clearWarning() },
            onLock      = { triggerLockdown(state) }
        )
    }

    // ─── Trigger device lockdown ─────────────────────────────────────
    private fun triggerLockdown(state: CallState) {
        if (_callState.value.action == CallAction.LOCKED) return
        _callState.value = _callState.value.copy(action = CallAction.LOCKED)

        serviceScope.launch {
            // 1. Notify family immediately
            familyNotifier.notifyScamDetected(
                phoneNumber = state.phoneNumber,
                transcript  = bhashiniStreamer.fullTranscript,
                pattern     = state.latestAnalysis?.pattern?.labelHindi ?: "ठगी",
                riskScore   = state.confidenceScore
            )

            // 2. Lock device via DevicePolicyManager
            DeviceLockManager.lockDevice(applicationContext)

            // 3. End the call
            stopCapture()
        }
    }

    // ─── Clear warning (user override) ───────────────────────────────
    private fun clearWarning() {
        _callState.value = _callState.value.copy(action = CallAction.MONITORING)
        overlayManager.dismissAll()
    }

    // ─── Stop capture ────────────────────────────────────────────────
    private fun stopCapture() {
        if (!isCapturing) return
        isCapturing = false

        val finalState = _callState.value
        val duration = (System.currentTimeMillis() - finalState.callStartTime) / 1000

        // Save call record to database
        serviceScope.launch {
            repository.saveCallRecord(
                CallRecord(
                    phoneNumber = finalState.phoneNumber,
                    callerName = finalState.callerName,
                    startTime = finalState.callStartTime,
                    endTime = System.currentTimeMillis(),
                    duration = duration,
                    riskLevel = finalState.riskLevel,
                    pattern = finalState.latestAnalysis?.pattern ?: ScamPattern.UNKNOWN,
                    confidenceScore = finalState.confidenceScore,
                    transcript = bhashiniStreamer.fullTranscript,
                    action = finalState.action
                )
            )
        }

        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        bhashiniStreamer.disconnect()
        overlayManager.dismissAll()
        sessionManager.endSession()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    // ─── Helpers ────────────────────────────────────────────────────
    private var lastLLMTime = 0L
    private fun shouldRunLLM(): Boolean {
        val now = System.currentTimeMillis()
        return if (now - lastLLMTime > 20_000) { lastLLMTime = now; true } else false
    }

    private fun isAfterHours(): Boolean {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return hour < 8 || hour >= 22
    }

    private fun triggerDeviceLock() {
        DeviceLockManager.lockDevice(applicationContext)
    }

    private fun buildNotification(message: String): Notification {
        val tapIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, ScamShieldApp.CHANNEL_SHIELD_ACTIVE)
            .setSmallIcon(R.drawable.ic_shield)
            .setContentTitle("🛡️ ScamShield Active")
            .setContentText(message)
            .setOngoing(true)
            .setContentIntent(tapIntent)
            .build()
    }

    private fun updateNotification(message: String) {
        val notification = buildNotification(message)
        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(NOTIF_ID, notification)
    }

    override fun onDestroy() {
        stopCapture()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START  = "com.scamshield.START"
        const val ACTION_STOP   = "com.scamshield.STOP"
        const val ACTION_LOCK   = "com.scamshield.LOCK"
        const val EXTRA_PHONE   = "phone"
        const val EXTRA_VOIP    = "voip"
        const val EXTRA_LANG    = "lang"
    }
}
