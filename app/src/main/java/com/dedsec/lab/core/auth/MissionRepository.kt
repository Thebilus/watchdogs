package com.dedsec.lab.core.auth

import com.dedsec.lab.core.crypto.SecurePrefs
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MissionRepository @Inject constructor(
    private val prefs: SecurePrefs
) {
    fun isComplete(id: String): Boolean = prefs.get("mission_$id") == "verified"

    fun mark(id: String) {
        prefs.put("mission_$id", "verified")
    }

    fun reset() {
        listOf("ed25519", "hibp", "sni", "oui", "onvif").forEach {
            prefs.remove("mission_$it")
        }
    }

    fun completedCount(): Int = listOf("ed25519", "hibp", "sni", "oui", "onvif").count { isComplete(it) }
}
