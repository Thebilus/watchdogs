package com.dedsec.lab.core.auth

import android.util.Base64
import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.crypto.CryptoRepository
import com.dedsec.lab.core.db.TargetDao
import com.dedsec.lab.core.db.TargetEntity
import com.dedsec.lab.core.db.TokenDao
import com.dedsec.lab.core.db.TokenEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthorizationService @Inject constructor(
    private val targets: TargetDao,
    private val tokens: TokenDao,
    private val crypto: CryptoRepository,
    private val audit: AuditRepository
) {
    fun observeTargets(): Flow<List<TargetEntity>> = targets.observeAll()
    fun observeTokens(): Flow<List<TokenEntity>> = tokens.observeAll()

    suspend fun createDemoTarget(
        target: String,
        scopes: List<String>
    ): TargetEntity = withContext(Dispatchers.IO) {
        val clean = normalizeTarget(target)
        require(clean.isNotBlank()) { "Target is empty" }
        require(!clean.contains('\n')) { "Invalid target" }
        val material = crypto.createTargetKeys()
        val entity = TargetEntity(
            targetId = UUID.randomUUID().toString(),
            target = clean,
            scope = scopes.distinct().joinToString(","),
            publicKey = material.publicKeyBase64,
            encryptedPrivateKey = material.encryptedPrivateKey,
            demo = true,
            createdAt = System.currentTimeMillis()
        )
        targets.insert(entity)
        audit.append(
            "AUTHORIZATION_TARGET",
            "Demo target keypair created for $clean. Private key sealed by Android Keystore.",
            "targetId=${entity.targetId};publicKey=${entity.publicKey.take(32)}"
        )
        entity
    }

    suspend fun issueDemoToken(targetId: String, ttlHours: Int = 24): TokenEntity =
        withContext(Dispatchers.IO) {
            val target = targets.byId(targetId) ?: throw AuthorizationException("Target not found")
            val encryptedPrivate = target.encryptedPrivateKey
                ?: throw AuthorizationException("This target has no local signing key. Import a signed token instead.")
            val payload = AuthorizationPayload.new(
                target.target,
                target.scope.split(",").filter { it.isNotBlank() },
                ttlHours * 60L * 60L * 1000L
            )
            val canonical = payload.canonical()
            val signature = crypto.signAsTarget(
                encryptedPrivate,
                canonical.toByteArray(Charsets.UTF_8)
            )
            val entity = TokenEntity(
                tokenId = UUID.randomUUID().toString(),
                targetId = target.targetId,
                target = target.target,
                scope = payload.scope.joinToString(","),
                payload = canonical,
                signature = Base64.encodeToString(signature, Base64.NO_WRAP),
                issuedAt = payload.issuedAt,
                expiresAt = payload.expiresAt
            )
            tokens.insert(entity)
            audit.append(
                "AUTHORIZATION_ISSUED",
                "Ed25519 authorization issued for ${target.target}.",
                "tokenId=${entity.tokenId};scope=${entity.scope};exp=${entity.expiresAt}"
            )
            entity
        }

    suspend fun validate(
        tokenId: String,
        requiredScope: String,
        expectedTarget: String? = null,
        auditSuccess: Boolean = true
    ): AuthorizedContext = withContext(Dispatchers.IO) {
        val token = tokens.byId(tokenId) ?: throw AuthorizationException("Authorization token not found")
        if (token.revoked) throw AuthorizationException("Authorization revoked")
        if (token.expiresAt < System.currentTimeMillis()) throw AuthorizationException("Authorization expired")
        val target = targets.byId(token.targetId) ?: throw AuthorizationException("Target key not found")
        val payload = AuthorizationPayload.parse(token.payload)
            ?: throw AuthorizationException("Malformed authorization payload")
        if (payload.target != target.target) throw AuthorizationException("Target mismatch")
        if (requiredScope !in payload.scope) {
            throw AuthorizationException("Token does not grant scope: $requiredScope")
        }
        if (expectedTarget != null && normalizeTarget(expectedTarget) != normalizeTarget(payload.target)) {
            throw AuthorizationException("Token is for ${payload.target}, not $expectedTarget")
        }
        val signature = runCatching { Base64.decode(token.signature, Base64.NO_WRAP) }
            .getOrElse { throw AuthorizationException("Malformed signature") }
        val valid = crypto.verifyTarget(
            target.publicKey,
            signature,
            payload.canonical().toByteArray(Charsets.UTF_8)
        )
        if (!valid) {
            audit.append(
                "AUTHORIZATION_FAILED",
                "Ed25519 signature rejected for ${token.target}.",
                "tokenId=$tokenId;scope=$requiredScope"
            )
            throw AuthorizationException("Ed25519 signature invalid. Operation refused.")
        }
        if (auditSuccess) {
            audit.append(
                "AUTHORIZATION_VALID",
                "Signature verified for ${payload.target}; scope $requiredScope.",
                "tokenId=$tokenId;nonce=${payload.nonce}"
            )
        }
        AuthorizedContext(token.tokenId, payload.target, payload.scope, payload.expiresAt)
    }

    suspend fun latestValid(): TokenEntity? = withContext(Dispatchers.IO) {
        tokens.latestValid(System.currentTimeMillis())
    }

    suspend fun revoke(tokenId: String) = withContext(Dispatchers.IO) {
        tokens.revoke(tokenId)
        audit.append("AUTHORIZATION_REVOKED", "Authorization revoked.", "tokenId=$tokenId")
    }

    suspend fun deleteTarget(targetId: String) = withContext(Dispatchers.IO) {
        targets.delete(targetId)
        audit.append("TARGET_DELETED", "Target authorization record deleted.", "targetId=$targetId")
    }

    suspend fun verifyDemoSignature(tokenId: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { validate(tokenId, Scope.NETWORK, auditSuccess = false); true }.getOrDefault(false)
    }

    private fun normalizeTarget(input: String): String {
        return input.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .lowercase()
    }
}
