package com.scamshield.india.data

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.VideoProfile
import com.scamshield.india.data.model.CallState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallManager @Inject constructor() {

    private val _currentCall = MutableStateFlow<Call?>(null)
    val currentCall = _currentCall.asStateFlow()

    private val _callState = MutableStateFlow(CallState())
    val callState = _callState.asStateFlow()

    private var inCallService: InCallService? = null

    fun setInCallService(service: InCallService?) {
        this.inCallService = service
    }

    fun updateCall(call: Call?) {
        _currentCall.value = call
        if (call == null) {
            _callState.value = CallState()
        }
    }

    fun updateCallState(state: CallState) {
        _callState.value = state
    }

    fun answer() {
        _currentCall.value?.answer(VideoProfile.STATE_AUDIO_ONLY)
    }

    fun disconnect() {
        _currentCall.value?.disconnect()
    }

    fun reject() {
        _currentCall.value?.reject(false, null)
    }

    fun setMute(muted: Boolean) {
        inCallService?.setMuted(muted)
    }

    fun setSpeaker(enabled: Boolean) {
        val route = if (enabled) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        inCallService?.setAudioRoute(route)
    }

    fun updateAudioState(audioState: CallAudioState) {
        _callState.value = _callState.value.copy(
            isMuted = audioState.isMuted,
            isSpeakerOn = audioState.route == CallAudioState.ROUTE_SPEAKER
        )
    }
}
