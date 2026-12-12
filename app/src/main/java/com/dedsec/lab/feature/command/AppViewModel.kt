package com.dedsec.lab.feature.command

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.ConsentRepository
import com.dedsec.lab.core.auth.MissionRepository
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.ModuleStatusEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val consent: ConsentRepository,
    private val audit: AuditRepository,
    private val missions: MissionRepository,
    statuses: ModuleStatusDao,
    private val monitor: SystemMonitor
) : ViewModel() {
    val accepted: StateFlow<Boolean> = consent.accepted
    val system: StateFlow<SystemSnapshot> = flow {
        while (true) {
            emit(monitor.snapshot())
            delay(2_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SystemSnapshot())

    val moduleStatus: StateFlow<List<ModuleStatusEntity>> = statuses.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val auditCount: StateFlow<Int> = audit.observe()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val missionCount: StateFlow<Int> = flow {
        while (true) {
            emit(missions.completedCount())
            delay(1_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), missions.completedCount())

    val consentJurisdiction: String? get() = consent.jurisdiction()

    fun acceptConsent(jurisdiction: String) = consent.accept(jurisdiction)

    fun revokeConsent() = consent.revoke()
}
