package com.dedsec.lab.core.auth

import java.util.Base64
import java.util.UUID

object Scope {
    const val OSINT = "osint"
    const val NETWORK = "network"
    const val CAMERA = "camera"
    const val PHISHING = "phishing"

    val all = listOf(OSINT, NETWORK, CAMERA, PHISHING)

    fun label(scope: String): String = when (scope) {
        OSINT -> "PROFILER / OSINT"
        NETWORK -> "NETHACK / NETWORK"
        CAMERA -> "WATCHTOWER / CAMERA"
        PHISHING -> "PHISHGUARD / AWARENESS"
        else -> scope.uppercase()
    }
}

data class AuthorizationPayload(
    val target: String,
    val scope: List<String>,
    val nonce: String,
    val issuedAt: Long,
    val expiresAt: Long
) {
    fun canonical(): String {
        val encoder = Base64.getUrlEncoder().withoutPadding()
        val targetEncoded = encoder.encodeToString(target.toByteArray(Charsets.UTF_8))
        val scopeEncoded = encoder.encodeToString(scope.joinToString(",").toByteArray(Charsets.UTF_8))
        return buildString {
            appendLine("DEDSEC-AUTH-v1")
            appendLine("target=$targetEncoded")
            appendLine("scope=$scopeEncoded")
            appendLine("nonce=$nonce")
            appendLine("iat=$issuedAt")
            appendLine("exp=$expiresAt")
        }.trim()
    }

    companion object {
        fun new(target: String, scope: List<String>, ttlMillis: Long = 24 * 60 * 60 * 1000L): AuthorizationPayload {
            val now = System.currentTimeMillis()
            return AuthorizationPayload(
                target = target.trim(),
                scope = scope.distinct(),
                nonce = UUID.randomUUID().toString(),
                issuedAt = now,
                expiresAt = now + ttlMillis
            )
        }

        fun parse(raw: String): AuthorizationPayload? {
            val lines = raw.lineSequence().toList()
            if (lines.firstOrNull() != "DEDSEC-AUTH-v1") return null
            val map = lines.drop(1).mapNotNull { line ->
                val index = line.indexOf('=')
                if (index <= 0) null else line.substring(0, index) to line.substring(index + 1)
            }.toMap()
            val decoder = Base64.getUrlDecoder()
            val target = map["target"]?.let {
                String(decoder.decode(it), Charsets.UTF_8)
            } ?: return null
            val scope = map["scope"]?.let {
                String(decoder.decode(it), Charsets.UTF_8)
            }?.split(",")?.filter { it.isNotBlank() } ?: return null
            return AuthorizationPayload(
                target = target,
                scope = scope,
                nonce = map["nonce"] ?: return null,
                issuedAt = map["iat"]?.toLongOrNull() ?: return null,
                expiresAt = map["exp"]?.toLongOrNull() ?: return null
            )
        }
    }
}

data class AuthorizedContext(
    val tokenId: String,
    val target: String,
    val scope: List<String>,
    val expiresAt: Long
)

class AuthorizationException(message: String) : IllegalStateException(message)
