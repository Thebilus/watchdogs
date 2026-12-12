package com.dedsec.lab.core.auth

import com.dedsec.lab.core.crypto.SecurePrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsentRepository @Inject constructor(
    private val prefs: SecurePrefs
) {
    private val _accepted = MutableStateFlow(readAccepted())
    val accepted: StateFlow<Boolean> = _accepted

    private fun readAccepted(): Boolean {
        val raw = prefs.get(KEY) ?: return false
        return runCatching { JSONObject(raw).optBoolean("accepted", false) }.getOrDefault(false)
    }

    fun accept(jurisdiction: String) {
        val value = JSONObject()
            .put("accepted", true)
            .put("jurisdiction", jurisdiction)
            .put("version", 1)
            .put("acceptedAt", System.currentTimeMillis())
            .toString()
        prefs.put(KEY, value)
        _accepted.value = true
    }

    fun revoke() {
        prefs.remove(KEY)
        _accepted.value = false
    }

    fun jurisdiction(): String? {
        val raw = prefs.get(KEY) ?: return null
        return runCatching { JSONObject(raw).optString("jurisdiction") }.getOrNull()
    }

    fun acceptedAt(): Long {
        val raw = prefs.get(KEY) ?: return 0L
        return runCatching { JSONObject(raw).optLong("acceptedAt") }.getOrDefault(0L)
    }

    companion object {
        private const val KEY = "consent_v1"
    }
}
