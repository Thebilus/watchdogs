package com.dedsec.lab.feature.phishguard

import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.Scope
import com.dedsec.lab.core.crypto.SecurePrefs
import com.dedsec.lab.core.db.ContactEntity
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.ModuleStatusEntity
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class CampaignSummary(
    val id: Long,
    val name: String,
    val status: String,
    val launched: String,
    val completed: String,
    val results: String
)

@Singleton
class PhishGuardEngine @Inject constructor(
    private val prefs: SecurePrefs,
    private val ledger: ConsentLedger,
    private val auth: AuthorizationService,
    private val audit: AuditRepository,
    private val statuses: ModuleStatusDao
) {
    fun configured(): Boolean = prefs.has(KEY_URL) && prefs.has(KEY_API)

    fun server(): String = prefs.get(KEY_URL).orEmpty()

    fun apiConfigured(): Boolean = prefs.has(KEY_API)

    fun saveConfig(url: String, apiKey: String) {
        val clean = url.trim().let { if (it.endsWith('/')) it else "$it/" }
        prefs.put(KEY_URL, clean)
        prefs.put(KEY_API, apiKey.trim())
    }

    private fun api(): GophishApi = GophishFactory.create(prefs.get(KEY_URL) ?: error("Gophish URL is not configured"))

    private fun key(): String = prefs.get(KEY_API) ?: error("Gophish API key is not configured")

    suspend fun listCampaigns(tokenId: String): List<CampaignSummary> = withContext(Dispatchers.IO) {
        auth.validate(tokenId, Scope.PHISHING)
        val response = api().campaigns(key())
        response.map { obj ->
            CampaignSummary(
                id = obj.get("id")?.asLong ?: 0L,
                name = obj.get("name")?.asString ?: "(unnamed)",
                status = obj.get("status")?.asString ?: "UNKNOWN",
                launched = obj.get("launch_date")?.asString.orEmpty(),
                completed = obj.get("completed_date")?.asString.orEmpty(),
                results = obj.get("results")?.takeIf { it.isJsonArray }?.asJsonArray?.size()?.toString() ?: "0"
            )
        }
    }

    suspend fun createCampaign(
        tokenId: String,
        name: String,
        templateName: String,
        pageName: String,
        smtpName: String,
        targetUrl: String,
        contactEmails: List<String>
    ): CampaignSummary = withContext(Dispatchers.IO) {
        auth.validate(tokenId, Scope.PHISHING)
        require(name.isNotBlank()) { "Campaign name is required" }
        require(contactEmails.isNotEmpty()) { "Select at least one consented contact" }
        val contacts = ledger.all().filter { it.email in contactEmails }
        require(contacts.size == contactEmails.size) { "One or more contacts are not in the consent ledger" }
        contacts.forEach { contact ->
            if (!ledger.verify(contact)) {
                audit.append(
                    "CONSENT_REJECTED",
                    "Campaign blocked: consent signature invalid for ${contact.email}.",
                    "campaign=$name"
                )
                throw IllegalStateException("Consent signature invalid for ${contact.email}")
            }
        }
        val body = JsonObject().apply {
            addProperty("name", name.trim())
            addProperty("url", targetUrl.trim())
            addProperty("launch_date", "0001-01-01T00:00:00Z")
            add("template", JsonObject().apply { addProperty("name", templateName) })
            add("page", JsonObject().apply { addProperty("name", pageName) })
            add("smtp", JsonObject().apply { addProperty("name", smtpName) })
            add("groups", JsonArray().apply { add(JsonObject().apply { addProperty("name", "WD Consensus") }) })
        }
        val created = api().createCampaign(key(), body)
        val id = created.get("id")?.asLong ?: 0L
        statuses.upsert(
            ModuleStatusEntity(
                module = "phishguard",
                lastRun = System.currentTimeMillis(),
                findings = contacts.size,
                detail = "Campaign $name / ${contacts.size} consented targets"
            )
        )
        audit.append(
            "AWARENESS_CAMPAIGN",
            "Gophish campaign created after consent verification.",
            "campaign=$name;id=$id;contacts=${contacts.joinToString(",") { it.email }}"
        )
        CampaignSummary(
            id = id,
            name = created.get("name")?.asString ?: name,
            status = created.get("status")?.asString ?: "CREATED",
            launched = created.get("launch_date")?.asString.orEmpty(),
            completed = "",
            results = "0"
        )
    }

    companion object {
        private const val KEY_URL = "gophish_url"
        private const val KEY_API = "gophish_api_key"
    }
}
