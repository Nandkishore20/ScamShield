package com.scamshield.india.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scamshield.india.data.local.*
import com.scamshield.india.data.model.*
import com.scamshield.india.ml.IndicAsrManager
import com.scamshield.india.ml.KeywordSpotter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

// ══════════════════════════════════════════════════════════════════
//  CALL LOG VIEW MODEL
// ══════════════════════════════════════════════════════════════════
@HiltViewModel
class CallLogViewModel @Inject constructor(
    private val dao: CallRecordDao
) : ViewModel() {

    private val _filter = MutableStateFlow(com.scamshield.india.ui.screens.CallLogFilter.ALL)
    val activeFilter: StateFlow<com.scamshield.india.ui.screens.CallLogFilter> = _filter.asStateFlow()

    val allRecords: StateFlow<List<CallRecord>> = dao.getAllRecords()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(f: com.scamshield.india.ui.screens.CallLogFilter) { _filter.value = f }
}

// ══════════════════════════════════════════════════════════════════
//  CALL DETAIL VIEW MODEL
// ══════════════════════════════════════════════════════════════════
@HiltViewModel
class CallDetailViewModel @Inject constructor(
    private val dao: CallRecordDao
) : ViewModel() {

    fun getRecord(id: Long): Flow<CallRecord?> = flow {
        emit(dao.getRecordById(id))
    }
}

// ══════════════════════════════════════════════════════════════════
//  FAMILY VIEW MODEL
// ══════════════════════════════════════════════════════════════════
@HiltViewModel
class FamilyViewModel @Inject constructor(
    private val dao: FamilyContactDao
) : ViewModel() {

    val contacts: StateFlow<List<FamilyContact>> = dao.getAllContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addContact(c: FamilyContact) {
        viewModelScope.launch { dao.insert(c) }
    }

    fun deleteContact(c: FamilyContact) {
        viewModelScope.launch { dao.delete(c) }
    }

    fun togglePrimary(c: FamilyContact) {
        viewModelScope.launch { dao.update(c.copy(isPrimary = !c.isPrimary)) }
    }

    fun toggleWarnNotify(c: FamilyContact) {
        viewModelScope.launch { dao.update(c.copy(notifyOnWarn = !c.notifyOnWarn)) }
    }

    fun toggleLockNotify(c: FamilyContact) {
        viewModelScope.launch { dao.update(c.copy(notifyOnLock = !c.notifyOnLock)) }
    }
}

// ══════════════════════════════════════════════════════════════════
//  SETTINGS VIEW MODEL
// ══════════════════════════════════════════════════════════════════
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val indicAsrManager: IndicAsrManager,
    private val keywordSpotter: KeywordSpotter,
    @ApplicationContext private val context: Context
) : ViewModel() {

    // DataStore keys
    companion object {
        val KEY_SHIELD_ENABLED    = booleanPreferencesKey("shield_enabled")
        val KEY_WARN_THRESHOLD    = intPreferencesKey("warn_threshold")
        val KEY_LOCK_THRESHOLD    = intPreferencesKey("lock_threshold")
        val KEY_COUNTDOWN_SECS    = intPreferencesKey("countdown_secs")
        val KEY_LANGUAGE          = stringPreferencesKey("language")
        val KEY_AUTO_END          = booleanPreferencesKey("auto_end")
        val KEY_ELDER_MODE        = booleanPreferencesKey("elder_mode")
        val KEY_BIOMETRIC         = booleanPreferencesKey("biometric")
        val KEY_FAMILY_NOTIFY     = booleanPreferencesKey("family_notify")
        val KEY_ONBOARDING_DONE   = booleanPreferencesKey("onboarding_done")
        val KEY_RETENTION_DAYS    = intPreferencesKey("retention_days")
        val KEY_INDIC_LANGS       = stringSetPreferencesKey("indic_languages")
        val KEY_MODELS_READY      = stringSetPreferencesKey("models_ready")
    }

    val preferences: StateFlow<UserPreferences> = dataStore.data
        .map { prefs ->
            UserPreferences(
                shieldEnabled         = prefs[KEY_SHIELD_ENABLED]  ?: true,
                warnThreshold         = prefs[KEY_WARN_THRESHOLD]  ?: 60,
                lockThreshold         = prefs[KEY_LOCK_THRESHOLD]  ?: 80,
                countdownSeconds      = prefs[KEY_COUNTDOWN_SECS]  ?: 30,
                language              = prefs[KEY_LANGUAGE]        ?: "hi",
                autoEndScamCall       = prefs[KEY_AUTO_END]        ?: true,
                elderModeEnabled      = prefs[KEY_ELDER_MODE]      ?: true,
                biometricEnabled      = prefs[KEY_BIOMETRIC]       ?: false,
                familyNotifyEnabled   = prefs[KEY_FAMILY_NOTIFY]   ?: true,
                onboardingCompleted   = prefs[KEY_ONBOARDING_DONE] ?: false,
                transcriptRetentionDays = prefs[KEY_RETENTION_DAYS] ?: 30,
                selectedIndicLanguages = prefs[KEY_INDIC_LANGS] ?: setOf("hi"),
                modelsDownloaded      = prefs[KEY_MODELS_READY] ?: emptySet()
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val modelDownloadStatus: StateFlow<Map<String, Float>> = indicAsrManager.downloadStatus
    val activeLocalModel: StateFlow<String> = indicAsrManager.activeModel

    private val _testTranscript = MutableStateFlow("")
    val testTranscript: StateFlow<String> = _testTranscript.asStateFlow()

    private val _testKeywordHits = MutableStateFlow<List<KeywordHit>>(emptyList())
    val testKeywordHits: StateFlow<List<KeywordHit>> = _testKeywordHits.asStateFlow()

    private val _isTesting = MutableStateFlow(false)
    val isTesting: StateFlow<Boolean> = _isTesting.asStateFlow()

    private var audioRecord: AudioRecord? = null
    private var testJob: Job? = null

    init {
        // Trigger initial model load on startup
        viewModelScope.launch {
            val prefs = preferences.first()
            if (prefs.onboardingCompleted) {
                indicAsrManager.loadModels(prefs.selectedIndicLanguages)
            }
        }

        // Listen for transcripts and run diagnostic detection
        viewModelScope.launch {
            indicAsrManager.transcriptFlow.collect { text ->
                if (_isTesting.value) {
                    _testTranscript.value = text
                    val hits = keywordSpotter.scan(text)
                    if (hits.isNotEmpty()) {
                        _testKeywordHits.value = (_testKeywordHits.value + hits).distinctBy { it.keyword }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun runLocalAiTest() {
        if (_isTesting.value) {
            stopLocalAiTest()
            return
        }

        keywordSpotter.reset()
        _testKeywordHits.value = emptyList()
        _testTranscript.value = "AI is listening... Speak now!"
        _isTesting.value = true

        testJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                // NASA-Grade: Explicit Permission Check
                val hasPermission = androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.RECORD_AUDIO
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED

                if (!hasPermission) {
                    _testTranscript.value = "Error: Permission denied"
                    _isTesting.value = false
                    return@launch
                }

                val minBufSize = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                
                try {
                    audioRecord = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                        maxOf(minBufSize, 3200)
                    )
                } catch (e: SecurityException) {
                    _testTranscript.value = "Error: Security Exception"
                    _isTesting.value = false
                    return@launch
                }

                if (audioRecord?.state != AudioRecord.STATE_INITIALIZED) {
                    _testTranscript.value = "Error: Mic init failed"
                    _isTesting.value = false
                    return@launch
                }

                audioRecord?.startRecording()
                val buffer = ShortArray(1600)

                while (_isTesting.value && isActive) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                    if (read > 0) {
                        indicAsrManager.processAudio(buffer.copyOf(read))
                    }
                }
            } catch (e: Exception) {
                Log.e("SettingsVM", "Test error", e)
                _testTranscript.value = "Test Failed: ${e.message}"
            } finally {
                stopLocalAiTest()
            }
        }
    }

    private fun stopLocalAiTest() {
        _isTesting.value = false
        testJob?.cancel()
        try {
            audioRecord?.stop()
        } catch (e: Exception) {}
        audioRecord?.release()
        audioRecord = null
    }

    override fun onCleared() {
        stopLocalAiTest()
        super.onCleared()
    }

    fun update(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            val current = preferences.value
            val updated = transform(current)
            
            // NASA-Grade Stability: Immediate UI update then trigger heavy tasks
            dataStore.edit { prefs ->
                prefs[KEY_SHIELD_ENABLED]  = updated.shieldEnabled
                prefs[KEY_WARN_THRESHOLD]  = updated.warnThreshold
                prefs[KEY_LOCK_THRESHOLD]  = updated.lockThreshold
                prefs[KEY_COUNTDOWN_SECS]  = updated.countdownSeconds
                prefs[KEY_LANGUAGE]        = updated.language
                prefs[KEY_AUTO_END]        = updated.autoEndScamCall
                prefs[KEY_ELDER_MODE]      = updated.elderModeEnabled
                prefs[KEY_BIOMETRIC]       = updated.biometricEnabled
                prefs[KEY_FAMILY_NOTIFY]   = updated.familyNotifyEnabled
                prefs[KEY_ONBOARDING_DONE] = updated.onboardingCompleted
                prefs[KEY_RETENTION_DAYS]  = updated.transcriptRetentionDays
                prefs[KEY_INDIC_LANGS]     = updated.selectedIndicLanguages
                prefs[KEY_MODELS_READY]    = updated.modelsDownloaded
            }

            // NASA-Grade: Safely trigger model loading
            if (updated.selectedIndicLanguages != current.selectedIndicLanguages && updated.selectedIndicLanguages.isNotEmpty()) {
                indicAsrManager.loadModels(updated.selectedIndicLanguages)
            }
        }
    }
}