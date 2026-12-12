package com.dedsec.lab.core.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.db.TargetEntity
import com.dedsec.lab.core.db.TokenEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthorizationUiState(
    val busy: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val targetInput: String = "",
    val selectedScopes: Set<String> = Scope.all.toSet()
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val service: AuthorizationService,
    private val missions: MissionRepository
) : ViewModel() {
    val targets: StateFlow<List<TargetEntity>> = service.observeTargets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tokens: StateFlow<List<TokenEntity>> = service.observeTokens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(AuthorizationUiState())
    val ui: StateFlow<AuthorizationUiState> = _ui

    fun setTarget(value: String) {
        _ui.value = _ui.value.copy(targetInput = value, error = null)
    }

    fun toggleScope(scope: String) {
        val current = _ui.value.selectedScopes.toMutableSet()
        if (scope in current) current.remove(scope) else current.add(scope)
        _ui.value = _ui.value.copy(selectedScopes = current)
    }

    fun createTarget() {
        val state = _ui.value
        if (state.targetInput.isBlank()) {
            _ui.value = state.copy(error = "Enter a target IP, hostname or identifier")
            return
        }
        if (state.selectedScopes.isEmpty()) {
            _ui.value = state.copy(error = "Select at least one scope")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(busy = true, error = null, info = null)
            runCatching { service.createDemoTarget(state.targetInput, state.selectedScopes.toList()) }
                .onSuccess { target ->
                    _ui.value = _ui.value.copy(
                        busy = false,
                        info = "Target keypair created. Public key ${target.publicKey.take(16)}…",
                        targetInput = ""
                    )
                    issue(target.targetId)
                }
                .onFailure {
                    _ui.value = _ui.value.copy(busy = false, error = it.message)
                }
        }
    }

    fun issue(targetId: String) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(busy = true, error = null)
            runCatching { service.issueDemoToken(targetId) }
                .onSuccess { token ->
                    _ui.value = _ui.value.copy(
                        busy = false,
                        info = "Ed25519 authorization issued for ${token.target}."
                    )
                }
                .onFailure { _ui.value = _ui.value.copy(busy = false, error = it.message) }
        }
    }

    fun verifyToken(token: TokenEntity) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(busy = true, error = null, info = null)
            runCatching {
                service.validate(token.tokenId, Scope.NETWORK, auditSuccess = false)
            }.onSuccess {
                missions.mark("ed25519")
                _ui.value = _ui.value.copy(
                    busy = false,
                    info = "Signature valid. Ed25519 verification is cryptographically enforced."
                )
            }.onFailure {
                _ui.value = _ui.value.copy(busy = false, error = it.message)
            }
        }
    }

    fun revoke(token: TokenEntity) {
        viewModelScope.launch { service.revoke(token.tokenId) }
    }

    fun deleteTarget(target: TargetEntity) {
        viewModelScope.launch { service.deleteTarget(target.targetId) }
    }

    fun clearMessage() {
        _ui.value = _ui.value.copy(error = null, info = null)
    }
}
