package com.dedsec.lab.feature.nethack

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

data class NetHackUiState(
    val selectedTokenId: String? = null,
    val target: String = "",
    val concurrency: Int = 64,
    val scan: ScanResult? = null,
    val tls: TlsReport? = null,
    val macInput: String = "",
    val macVendor: MacVendor? = null,
    val loading: Boolean = false,
    val loadingLabel: String = "",
    val error: String? = null,
    val tab: Int = 0
)

@HiltViewModel
class NetHackViewModel @Inject constructor(
    private val engine: NetHackEngine,
    private val auth: AuthorizationService,
    private val missions: MissionRepository
) : ViewModel() {
    val tokens: StateFlow<List<TokenEntity>> = auth.observeTokens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(NetHackUiState())
    val ui: StateFlow<NetHackUiState> = _ui

    init {
        viewModelScope.launch {
            auth.observeTokens().collect { list ->
                val valid = list.firstOrNull { !it.revoked && it.expiresAt > System.currentTimeMillis() }
                if (valid != null && _ui.value.selectedTokenId == null) {
                    _ui.value = _ui.value.copy(selectedTokenId = valid.tokenId, target = valid.target)
                }
            }
        }
    }

    fun selectToken(id: String) {
        val token = tokens.value.firstOrNull { it.tokenId == id }
        _ui.value = _ui.value.copy(
            selectedTokenId = id,
            target = token?.target ?: _ui.value.target
        )
    }

    fun setTarget(value: String) {
        _ui.value = _ui.value.copy(target = value)
    }

    fun setConcurrency(value: Int) {
        _ui.value = _ui.value.copy(concurrency = value)
    }

    fun setMac(value: String) {
        _ui.value = _ui.value.copy(macInput = value, macVendor = null)
    }

    fun setTab(value: Int) {
        _ui.value = _ui.value.copy(tab = value)
    }

    fun scan() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        if (state.target.isBlank()) {
            _ui.value = state.copy(error = "Enter an authorized target")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, loadingLabel = "TCP SWEEP")
            runCatching { engine.scan(state.selectedTokenId, state.target.trim(), state.concurrency) }
                .onSuccess { _ui.value = _ui.value.copy(loading = false, scan = it, tab = 0) }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun inspectTls() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, loadingLabel = "TLS CLIENTHELLO")
            runCatching { engine.inspectTls(state.selectedTokenId, state.target.trim(), 443) }
                .onSuccess {
                    missions.mark("sni")
                    _ui.value = _ui.value.copy(loading = false, tls = it, tab = 1)
                }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun lookupMac() {
        val state = _ui.value
        if (state.macInput.isBlank()) {
            _ui.value = state.copy(error = "Enter a MAC address")
            return
        }
        val result = engine.lookupMac(state.macInput)
        if (result.known) missions.mark("oui")
        _ui.value = state.copy(macVendor = result, error = if (result.known) null else "OUI prefix is not in the bundled table")
    }
}
