package com.dedsec.lab

import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.AuthorizationPayload
import com.dedsec.lab.core.crypto.Ed25519Service
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class CryptoCoreTest {
    @Test
    fun authorizationPayloadRoundTripsExactly() {
        val payload = AuthorizationPayload.new(
            "lab.local",
            listOf("osint", "network", "camera"),
            60_000L
        )
        val canonical = payload.canonical()
        val parsed = AuthorizationPayload.parse(canonical)
        assertNotNull(parsed)
        assertEquals(payload.target, parsed!!.target)
        assertEquals(payload.scope, parsed.scope)
        assertEquals(payload.expiresAt, parsed.expiresAt)
        assertEquals(canonical, parsed.canonical())
    }

    @Test
    fun ed25519SignsAndRejectsTampering() {
        val service = Ed25519Service()
        val privateKeyset = service.generatePrivateKeyset()
        val publicKeyset = service.publicKeyFor(privateKeyset)
        val data = "DEDSEC-AUTH-v1|lab.local|network".toByteArray()
        val signature = service.sign(privateKeyset, data)
        assertTrue(service.verify(publicKeyset, signature, data))
        assertFalse(service.verify(publicKeyset, signature, "tampered".toByteArray()))
        val badSignature = signature.copyOf().also { it[0] = (it[0].toInt() xor 0xFF).toByte() }
        assertFalse(service.verify(publicKeyset, badSignature, data))
    }

    @Test
    fun base64EncodingMatchesCanonicalDecoding() {
        val payload = AuthorizationPayload.new("192.168.1.10", listOf("network"), 60_000L)
        val decoded = String(
            Base64.getUrlDecoder().decode(payload.canonical().lineSequence().first { it.startsWith("target=") }.substringAfter("=")),
            Charsets.UTF_8
        )
        assertEquals("192.168.1.10", decoded)
    }

    @Test
    fun sha256IsStable() {
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            AuditRepository.sha256("abc")
        )
    }
}
