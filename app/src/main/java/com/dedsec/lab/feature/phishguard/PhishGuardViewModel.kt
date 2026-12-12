package com.dedsec.lab.feature.phishguard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.db.ContactEntity
import com.dedsec.lab.core.db.TokenEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PhishGuardUiState(
    val selectedTokenId: String? = null,
    val server: String = "",
    val apiKey: String = "",
    val configured: Boolean = false,
    val campaigns: List<CampaignSummary> = emptyList(),
    val contactEmail: String = "",
    val contactName: String = "",
    val contactNote: String = "",
    val contactConsent: Boolean = false,
    val selectedContacts: Set<String> = emptySet(),
    val campaignName: String = "",
    val templateName: String = "WD Awareness",
    val pageName: String = "WD Landing",
    val smtpName: String = "WD SMTP",
    val targetUrl: String = "https://lab.local/training",
    val qrPayload: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

@HiltViewModel
class PhishGuardViewModel @Inject constructor(
    private val engine: PhishGuardEngine,
    private val ledger: ConsentLedger,
    private val auth: AuthorizationService
) : ViewModel() {
    val tokens: StateFlow<List<TokenEntity>> = auth.observeTokens()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val contacts: StateFlow<List<ContactEntity>> = ledger.observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _ui = MutableStateFlow(
        PhishGuardUiState(
            configured = engine.configured(),
            server = engine.server()
        )
    )
    val ui: StateFlow<PhishGuardUiState> = _ui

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

    fun setServer(value: String) {
        _ui.value = _ui.value.copy(server = value)
    }

    fun setApiKey(value: String) {
        _ui.value = _ui.value.copy(apiKey = value)
    }

    fun saveConfig() {
        val state = _ui.value
        runCatching { engine.saveConfig(state.server, state.apiKey) }
            .onSuccess {
                _ui.value = state.copy(configured = true, info = "Gophish endpoint saved in encrypted preferences.")
            }
            .onFailure { _ui.value = state.copy(error = it.message) }
    }

    fun loadCampaigns() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null)
            runCatching { engine.listCampaigns(state.selectedTokenId) }
                .onSuccess { _ui.value = _ui.value.copy(loading = false, campaigns = it) }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun setContactEmail(value: String) {
        _ui.value = _ui.value.copy(contactEmail = value)
    }

    fun setContactName(value: String) {
        _ui.value = _ui.value.copy(contactName = value)
    }

    fun setContactNote(value: String) {
        _ui.value = _ui.value.copy(contactNote = value)
    }

    fun setContactConsent(value: Boolean) {
        _ui.value = _ui.value.copy(contactConsent = value)
    }

    fun addContact() {
        val state = _ui.value
        if (!state.contactConsent) {
            _ui.value = state.copy(error = "You must confirm written consent before enrollment")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null)
            runCatching { ledger.attest(state.contactEmail, state.contactName, state.contactNote) }
                .onSuccess {
                    _ui.value = _ui.value.copy(
                        loading = false,
                        contactEmail = "",
                        contactName = "",
                        contactNote = "",
                        contactConsent = false,
                        info = "Consent attestation signed and linked to the audit chain."
                    )
                }
                .onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }

    fun removeContact(email: String) {
        viewModelScope.launch { ledger.delete(email) }
    }

    fun toggleContact(email: String) {
        val set = _ui.value.selectedContacts.toMutableSet()
        if (email in set) set.remove(email) else set.add(email)
        _ui.value = _ui.value.copy(selectedContacts = set)
    }

    fun setCampaignName(value: String) {
        _ui.value = _ui.value.copy(campaignName = value)
    }

    fun setTemplate(value: String) {
        _ui.value = _ui.value.copy(templateName = value)
    }

    fun setPage(value: String) {
        _ui.value = _ui.value.copy(pageName = value)
    }

    fun setSmtp(value: String) {
        _ui.value = _ui.value.copy(smtpName = value)
    }

    fun setTargetUrl(value: String) {
        _ui.value = _ui.value.copy(targetUrl = value)
    }

    fun showQr(email: String) {
        val contact = contacts.value.firstOrNull { it.email == email } ?: return
        _ui.value = _ui.value.copy(
            qrPayload = "DEDSEC-CONSENT\n${contact.email}\n${contact.canonical}\n${contact.consentToken}"
        )
    }

    fun dismissQr() {
        _ui.value = _ui.value.copy(qrPayload = null)
    }

    fun createCampaign() {
        val state = _ui.value
        if (state.selectedTokenId == null) {
            _ui.value = state.copy(error = "Select an authorization token")
            return
        }
        viewModelScope.launch {
            _ui.value = state.copy(loading = true, error = null, info = null)
            runCatching {
                engine.createCampaign(
                    tokenId = state.selectedTokenId,
                    name = state.campaignName,
                    templateName = state.templateName,
                    pageName = state.pageName,
                    smtpName = state.smtpName,
                    targetUrl = state.targetUrl,
                    contactEmails = state.selectedContacts.toList()
                )
            }.onSuccess { campaign ->
                _ui.value = _ui.value.copy(
                    loading = false,
                    info = "Campaign ${campaign.name} created in Gophish.",
                    campaignName = "",
                    selectedContacts = emptySet()
                )
                loadCampaigns()
            }.onFailure { _ui.value = _ui.value.copy(loading = false, error = it.message) }
        }
    }
}
