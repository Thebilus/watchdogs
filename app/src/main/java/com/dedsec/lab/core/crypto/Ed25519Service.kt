package com.dedsec.lab.core.crypto

import com.google.crypto.tink.InsecureSecretKeyAccess
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.PublicKeySign
import com.google.crypto.tink.PublicKeyVerify
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.signature.SignatureConfig
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Ed25519Service @Inject constructor() {

    init {
        SignatureConfig.register()
    }

    fun generatePrivateKeyset(): ByteArray {
        val handle = KeysetHandle.generateNew(
            com.google.crypto.tink.signature.SignatureKeyTemplates.ED25519
        )
        return TinkProtoKeysetFormat.serializeKeyset(handle, InsecureSecretKeyAccess.get())
    }

    fun publicKeyFor(privateKeyset: ByteArray): ByteArray {
        val handle = TinkProtoKeysetFormat.parseKeyset(privateKeyset, InsecureSecretKeyAccess.get())
        return TinkProtoKeysetFormat.serializeKeysetWithoutSecret(handle.publicKeysetHandle)
    }

    fun sign(privateKeyset: ByteArray, data: ByteArray): ByteArray {
        val handle = TinkProtoKeysetFormat.parseKeyset(privateKeyset, InsecureSecretKeyAccess.get())
        return handle.getPrimitive(PublicKeySign::class.java).sign(data)
    }

    fun verify(publicKeyset: ByteArray, signature: ByteArray, data: ByteArray): Boolean {
        return runCatching {
            val handle = TinkProtoKeysetFormat.parseKeysetWithoutSecret(publicKeyset)
            handle.getPrimitive(PublicKeyVerify::class.java).verify(signature, data)
            true
        }.getOrDefault(false)
    }
}
