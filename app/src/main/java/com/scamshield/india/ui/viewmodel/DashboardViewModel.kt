package com.scamshield.india.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scamshield.india.data.local.CallRecordDao
import com.scamshield.india.data.model.CallRecord
import com.scamshield.india.data.model.DashboardStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val callRecordDao: CallRecordDao
) : ViewModel() {

    private val _shieldActive = MutableStateFlow(true)
    val shieldActive: StateFlow<Boolean> = _shieldActive.asStateFlow()

    val recentCalls: StateFlow<List<CallRecord>> = callRecordDao
        .getRecentRecords(20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stats: StateFlow<DashboardStats> = combine(
        callRecordDao.getTotalCount(),
        callRecordDao.getScamCount(),
        callRecordDao.getBlockedCount()
    ) { total, scams, blocked ->
        DashboardStats(
            totalCallsScanned = total,
            scamsBlocked      = blocked,
            warningsShown     = scams,
            protectionDays    = 1
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    fun toggleShield() {
        _shieldActive.value = !_shieldActive.value
    }
}
