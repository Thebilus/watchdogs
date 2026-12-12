package com.dedsec.lab.feature.profiler

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.MissionRepository
import com.dedsec.lab.core.db.TokenEntity
import com.dedsec.lab.feature.command.ReportExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfilerUiState(
    val selectedTokenId: String? = null,
    val input: String = "",
    val inputType: ProfileInputType = ProfileInputType.USERNAME,
    val hibpProbe: String = "",
    val hibpApiKey: String = "",
    val hibpKeyConfigured: Boolean = false,
    val loading: Boolean = false,
    val progress: Int = 0,
    val progressTotal: Int = 0,
    val progressLabel: String = "",
    val report: ProfileReport? = null,
    val faceHints: FaceHints? = null,
    val error: String? = null,
    val tab: Int = 0,
    val exporting: Boolean = false,
    val exportedFile: java.io.File? = null
)

@HiltViewModel
class ProfilerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: ProfilerEngine,
    private val auth: AuthorizationService,
    private val faceService: FaceHintsService,
    private val missions: MissionRepository,
    private val exporter: ReportExporter
) : ViewModel() {
    val tokens: StateFlow<List<TokenEntity>> = auth.observeTokens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(ProfilerUiState(hibpKeyConfigured = engine.hibpKeyConfigured()))
    val ui: StateFlow<ProfilerUiState> = _ui

    init {
        viewModelScope.launch {
            auth.observeTokens().collect { list ->
                if (_ui.value.selectedTokenId == null) {
                    val valid = list.firstOrNull { !it.revoked && it.expiresAt > System.currentTimeMillis() }
                    if (valid != null) _ui.value = _ui.value.copy(selectedTokenId = valid.tokenId)
                }
            }
        }
    }

    fun selectToken(id: String) {
        _ui.value = _ui.value.copy(selectedTokenId = id)
    }

    fun setInput(value: String) {
        _ui.value = _ui.value.copy(input = value)
    }

    fun setHibpProbe(value: String) {
        _ui.value = _ui.value.copy(hibpProbe = value)
    }

    fun setHibpApiKey(value: String) {
        _ui.value = _ui.value.copy(hibpApiKey = value)
    }

    fun saveHibpApiKey() {
        engine.saveHibpApiKey(_ui.value.hibpApiKey)
        _ui.value = _ui.value.copy(
            hibpKeyConfigured = engine.hibpKeyConfigured(),
            hibpApiKey = "",
            error = null
        )
    }

    fun setType(type: ProfileInputType) {
        _ui.value = _ui.value.copy(inputType = type, report = null, error = null)
    }

    fun clearFaceHints() {
        _ui.value = _ui.value.copy(faceHints = null)
    }

    fun prepareUsername(handle: String) {
        _ui.value = _ui.value.copy(
            inputType = ProfileInputType.USERNAME,
            input = handle,
            report = null,
            error = null,
            tab = 0
        )
    }

    fun setTab(tab: Int) {
        _ui.value = _ui.value.copy(tab = tab)
    }

    fun run() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Create and select an authorization token first")
            return
        }
        if (state.input.isBlank()) {
            _ui.value = state.copy(error = "Enter an identifier")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, report = null, progress = 0)
            runCatching {
                engine.profile(
                    tokenId = state.selectedTokenId,
                    input = state.input,
                    type = state.inputType,
                    hibpProbe = state.hibpProbe.takeIf { it.isNotBlank() },
                    onProgress = { done, total, label ->
                        _ui.value = _ui.value.copy(progress = done, progressTotal = total, progressLabel = label)
                    }
                )
            }.onSuccess { report ->
                val breach = report.emailIntel?.breach
                if (breach?.checked == true &&
                    (breach.detail.startsWith("Hash suffix") || breach.detail == "No match in the k-anonymity range.")
                ) missions.mark("hibp")
                _ui.value = _ui.value.copy(
                    loading = false,
                    report = report,
                    tab = 0,
                    progress = report.scanned,
                    progressTotal = report.scanned
                )
            }.onFailure {
                _ui.value = _ui.value.copy(loading = false, error = it.message)
            }
        }
    }

    fun inspectFace(uri: Uri) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            runCatching { faceService.inspect(context, uri) }
                .onSuccess { hints -> _ui.value = _ui.value.copy(loading = false, faceHints = hints) }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun exportPdf() {
        val report = _ui.value.report ?: return
        viewModelScope.launch {
            _ui.value = _ui.value.copy(exporting = true, error = null)
            runCatching { exporter.exportProfile(report) }
                .onSuccess { _ui.value = _ui.value.copy(exporting = false, exportedFile = it) }
                .onFailure { _ui.value = _ui.value.copy(exporting = false, error = it.message) }
        }
    }

    fun clearExport() {
        _ui.value = _ui.value.copy(exportedFile = null)
    }

    fun pivotToNetHack(onNavigate: (String) -> Unit) {
        val report = _ui.value.report ?: return
        viewModelScope.launch {
            engine.logPivot(report.input, "NETHACK", report.type.name)
            onNavigate(report.input.substringAfter("@"))
        }
    }
}
