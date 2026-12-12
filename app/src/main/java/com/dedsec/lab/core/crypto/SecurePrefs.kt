package com.dedsec.lab.core.crypto

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurePrefs @Inject constructor(
    @ApplicationContext context: Context,
    private val vault: KeystoreVault
) {
    private val prefs = context.getSharedPreferences("dedsec_secure", Context.MODE_PRIVATE)

    fun put(key: String, value: String) {
        prefs.edit().putString(key, vault.encrypt(value.toByteArray(Charsets.UTF_8))).apply()
    }

    fun get(key: String): String? {
        val encoded = prefs.getString(key, null) ?: return null
        return runCatching { String(vault.decrypt(encoded), Charsets.UTF_8) }.getOrNull()
    }

    fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    fun has(key: String): Boolean = prefs.contains(key)
}
