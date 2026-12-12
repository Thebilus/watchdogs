package com.dedsec.lab.core.crypto

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class TargetKeyMaterial(
    val publicKeyBase64: String,
    val encryptedPrivateKey: String
)

@Singleton
class CryptoRepository @Inject constructor(
    private val vault: KeystoreVault,
    private val prefs: SecurePrefs,
    private val ed25519: Ed25519Service
) {
    private val keyMutex = Mutex()
    @Volatile
    private var cachedAuditKey: ByteArray? = null

    suspend fun auditKey(): ByteArray = keyMutex.withLock {
        cachedAuditKey?.let { return it }
        withContext(Dispatchers.IO) {
            val stored = prefs.get(AUDIT_KEY)
            val key = if (stored != null) {
                Base64.decode(stored, Base64.NO_WRAP)
            } else {
                ed25519.generatePrivateKeyset().also {
                    prefs.put(AUDIT_KEY, Base64.encodeToString(it, Base64.NO_WRAP))
                }
            }
            cachedAuditKey = key
            key
        }
    }

    suspend fun auditPublicKey(): ByteArray = withContext(Dispatchers.IO) {
        ed25519.publicKeyFor(auditKey())
    }

    suspend fun signAudit(data: ByteArray): ByteArray = withContext(Dispatchers.IO) {
        ed25519.sign(auditKey(), data)
    }

    suspend fun verifyAudit(publicKey: ByteArray, signature: ByteArray, data: ByteArray): Boolean =
        withContext(Dispatchers.IO) { ed25519.verify(publicKey, signature, data) }

    suspend fun createTargetKeys(): TargetKeyMaterial = withContext(Dispatchers.IO) {
        val private = ed25519.generatePrivateKeyset()
        val public = ed25519.publicKeyFor(private)
        TargetKeyMaterial(
            publicKeyBase64 = Base64.encodeToString(public, Base64.NO_WRAP),
            encryptedPrivateKey = vault.encrypt(private)
        )
    }

    suspend fun signAsTarget(encryptedPrivateKey: String, data: ByteArray): ByteArray =
        withContext(Dispatchers.IO) {
            val private = vault.decrypt(encryptedPrivateKey)
            ed25519.sign(private, data)
        }

    suspend fun verifyTarget(publicKeyBase64: String, signature: ByteArray, data: ByteArray): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val public = Base64.decode(publicKeyBase64, Base64.NO_WRAP)
                ed25519.verify(public, signature, data)
            }.getOrDefault(false)
        }

    fun strongBoxBacked(): Boolean = vault.isStrongBoxBacked

    companion object {
        private const val AUDIT_KEY = "audit_ed25519_private"
    }
}
