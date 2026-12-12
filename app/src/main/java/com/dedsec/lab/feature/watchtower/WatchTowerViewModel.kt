package com.dedsec.lab.feature.watchtower

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.MissionRepository
import com.dedsec.lab.core.db.TokenEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchTowerUiState(
    val selectedTokenId: String? = null,
    val devices: List<OnvifDevice> = emptyList(),
    val selected: OnvifDevice? = null,
    val probe: OnvifProbeReport? = null,
    val credential: CredentialTestResult? = null,
    val session: OnvifSession? = null,
    val ptz: PtzCommandResult? = null,
    val privacy: PrivacyMaskResult? = null,
    val loading: Boolean = false,
    val loadingLabel: String = "",
    val error: String? = null
)

@HiltViewModel
class WatchTowerViewModel @Inject constructor(
    private val engine: WatchTowerEngine,
    private val auth: AuthorizationService,
    private val missions: MissionRepository
) : ViewModel() {
    val tokens: StateFlow<List<TokenEntity>> = auth.observeTokens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(WatchTowerUiState())
    val ui: StateFlow<WatchTowerUiState> = _ui

    init {
        viewModelScope.launch {
            auth.observeTokens().collect { list ->
                val valid = list.firstOrNull { !it.revoked && it.expiresAt > System.currentTimeMillis() }
                if (valid != null && _ui.value.selectedTokenId == null) {
                    _ui.value = _ui.value.copy(selectedTokenId = valid.tokenId)
                }
            }
        }
    }

    fun selectToken(id: String) {
        _ui.value = _ui.value.copy(selectedTokenId = id)
    }

    fun selectDevice(device: OnvifDevice) {
        _ui.value = _ui.value.copy(selected = device, probe = null, credential = null, session = engine.sessionFor(device), privacy = null)
    }

    fun discover() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, loadingLabel = "WS-DISCOVERY")
            runCatching { engine.discover(state.selectedTokenId) }
                .onSuccess { devices ->
                    _ui.value = _ui.value.copy(loading = false, devices = devices)
                }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun probe() {
        val state = _ui.value
        val device = state.selected ?: return
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, loadingLabel = "ONVIF PROBE")
            runCatching { engine.probe(state.selectedTokenId, device) }
                .onSuccess {
                    missions.mark("onvif")
                    _ui.value = _ui.value.copy(loading = false, probe = it)
                }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun testCredentials() {
        val state = _ui.value
        val device = state.selected ?: return
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, loadingLabel = "AUTH TEST · MAX 3 · 5s BACKOFF")
            runCatching { engine.testCredentials(state.selectedTokenId, device, 3) }
                .onSuccess {
                    _ui.value = _ui.value.copy(
                        loading = false,
                        credential = it,
                        session = engine.sessionFor(device)
                    )
                    if (it.success) probe()
                }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun move(pan: Float, tilt: Float, zoom: Float) {
        val state = _ui.value
        val device = state.selected ?: return
        if (state.selectedTokenId == null) return
        viewModelScope.launch {
            runCatching { engine.move(state.selectedTokenId, device, pan, tilt, zoom) }
                .onSuccess { _ui.value = _ui.value.copy(ptz = it) }
                .onFailure { _ui.value = _ui.value.copy(error = it.message) }
        }
    }

    fun stop() {
        val state = _ui.value
        val device = state.selected ?: return
        if (state.selectedTokenId == null) return
        viewModelScope.launch {
            runCatching { engine.stop(state.selectedTokenId, device) }
                .onSuccess { _ui.value = _ui.value.copy(ptz = it) }
                .onFailure { _ui.value = _ui.value.copy(error = it.message) }
        }
    }

    fun engagePrivacyMask() {
        val state = _ui.value
        val device = state.selected ?: return
        if (state.selectedTokenId == null) return
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, loadingLabel = "PRIVACY MASK", error = null)
            runCatching { engine.engagePrivacyMask(state.selectedTokenId, device) }
                .onSuccess { _ui.value = _ui.value.copy(loading = false, privacy = it) }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }
}
