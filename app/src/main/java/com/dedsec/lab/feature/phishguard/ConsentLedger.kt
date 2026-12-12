package com.dedsec.lab.feature.phishguard

import android.util.Base64
import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.crypto.CryptoRepository
import com.dedsec.lab.core.db.ContactDao
import com.dedsec.lab.core.db.ContactEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsentLedger @Inject constructor(
    private val contacts: ContactDao,
    private val crypto: CryptoRepository,
    private val audit: AuditRepository
) {
    fun observe(): Flow<List<ContactEntity>> = contacts.observeAll()

    suspend fun all(): List<ContactEntity> = withContext(Dispatchers.IO) { contacts.all() }

    suspend fun attest(email: String, displayName: String, note: String): ContactEntity =
        withContext(Dispatchers.IO) {
            val normalized = email.trim().lowercase()
            require("@" in normalized) { "Invalid email address" }
            require(displayName.isNotBlank()) { "Display name is required" }
            val now = System.currentTimeMillis()
            val canonical = "DEDSEC-CONSENT-v1|$normalized|${displayName.trim()}|$now|${note.trim()}"
            val signature = crypto.signAudit(canonical.toByteArray(Charsets.UTF_8))
            val token = Base64.encodeToString(signature, Base64.NO_WRAP)
            val entity = ContactEntity(
                email = normalized,
                displayName = displayName.trim(),
                consentToken = token,
                canonical = canonical,
                note = note.trim(),
                consentedAt = now
            )
            contacts.insert(entity)
            audit.append(
                "CONSENT_ATTESTED",
                "Operator attested written consent for $normalized.",
                "canonical=$canonical;signed=true"
            )
            entity
        }

    suspend fun verify(contact: ContactEntity): Boolean = withContext(Dispatchers.IO) {
        val signature = runCatching { Base64.decode(contact.consentToken, Base64.NO_WRAP) }.getOrNull()
            ?: return@withContext false
        val publicKey = crypto.auditPublicKey()
        crypto.verifyAudit(publicKey, signature, contact.canonical.toByteArray(Charsets.UTF_8))
    }

    suspend fun delete(email: String) = withContext(Dispatchers.IO) {
        contacts.delete(email)
        audit.append("CONSENT_REVOKED", "Consent attestation removed.", "email=$email")
    }
}
