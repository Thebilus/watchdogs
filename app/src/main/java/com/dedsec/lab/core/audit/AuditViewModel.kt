package com.dedsec.lab.core.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.db.AuditEntity
import com.dedsec.lab.feature.command.ReportExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class AuditUiState(
    val verifying: Boolean = false,
    val verification: AuditVerification? = null,
    val exporting: Boolean = false,
    val exportedFile: File? = null,
    val error: String? = null
)

@HiltViewModel
class AuditViewModel @Inject constructor(
    private val repository: AuditRepository,
    private val exporter: ReportExporter
) : ViewModel() {
    val entries: StateFlow<List<AuditEntity>> = repository.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(AuditUiState())
    val ui: StateFlow<AuditUiState> = _ui

    fun verify() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(verifying = true, error = null)
            runCatching { repository.verify() }
                .onSuccess { _ui.value = _ui.value.copy(verifying = false, verification = it) }
                .onFailure { _ui.value = _ui.value.copy(verifying = false, error = it.message) }
        }
    }

    fun export() {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(exporting = true, error = null)
            val verification = runCatching { repository.verify() }.getOrDefault(
                AuditVerification(false, entries.value.size, null, "Verification failed")
            )
            runCatching { exporter.exportAudit(entries.value, verification) }
                .onSuccess { _ui.value = _ui.value.copy(exporting = false, exportedFile = it) }
                .onFailure { _ui.value = _ui.value.copy(exporting = false, error = it.message) }
        }
    }

    fun clearExport() {
        _ui.value = _ui.value.copy(exportedFile = null)
    }
}
