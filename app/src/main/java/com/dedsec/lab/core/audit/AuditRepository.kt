package com.dedsec.lab.core.audit

import android.util.Base64
import com.dedsec.lab.core.crypto.CryptoRepository
import com.dedsec.lab.core.db.AuditDao
import com.dedsec.lab.core.db.AuditEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

data class AuditVerification(
    val valid: Boolean,
    val entries: Int,
    val brokenAt: Long?,
    val detail: String
)

@Singleton
class AuditRepository @Inject constructor(
    private val dao: AuditDao,
    private val crypto: CryptoRepository
) {
    private val writeMutex = Mutex()

    fun observe(): Flow<List<AuditEntity>> = dao.observeAll()

    suspend fun append(kind: String, message: String, payload: String = ""): AuditEntity =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val previous = dao.last()
                val prevHash = previous?.hash ?: GENESIS
                val now = System.currentTimeMillis()
                val signedData = "$prevHash|$message|$payload"
                val signature = Base64.encodeToString(
                    crypto.signAudit(signedData.toByteArray(Charsets.UTF_8)),
                    Base64.NO_WRAP
                )
                val hash = sha256("$signedData|$signature|$now")
                val entry = AuditEntity(
                    kind = kind,
                    message = message,
                    payload = payload,
                    prevHash = prevHash,
                    signature = signature,
                    hash = hash,
                    createdAt = now
                )
                val id = dao.insert(entry)
                entry.copy(seq = id)
            }
        }

    suspend fun verify(): AuditVerification = withContext(Dispatchers.IO) {
        val entries = dao.all()
        val publicKey = crypto.auditPublicKey()
        var expectedPrev = GENESIS
        entries.forEachIndexed { index, entry ->
            if (entry.prevHash != expectedPrev) {
                return@withContext AuditVerification(
                    false,
                    entries.size,
                    entry.seq,
                    "Broken link at row ${index + 1}: previous hash mismatch"
                )
            }
            val signedData = "${entry.prevHash}|${entry.message}|${entry.payload}"
            val hash = sha256("$signedData|${entry.signature}|${entry.createdAt}")
            if (hash != entry.hash) {
                return@withContext AuditVerification(
                    false,
                    entries.size,
                    entry.seq,
                    "Payload hash mismatch at row ${index + 1}"
                )
            }
            val sig = runCatching { Base64.decode(entry.signature, Base64.NO_WRAP) }.getOrNull()
                ?: return@withContext AuditVerification(false, entries.size, entry.seq, "Bad signature encoding")
            if (!crypto.verifyAudit(publicKey, sig, signedData.toByteArray(Charsets.UTF_8))) {
                return@withContext AuditVerification(
                    false,
                    entries.size,
                    entry.seq,
                    "Ed25519 signature invalid at row ${index + 1}"
                )
            }
            expectedPrev = entry.hash
        }
        AuditVerification(true, entries.size, null, "Chain intact. All signatures valid.")
    }

    companion object {
        const val GENESIS = "0000000000000000000000000000000000000000000000000000000000000000"

        fun sha256(value: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
