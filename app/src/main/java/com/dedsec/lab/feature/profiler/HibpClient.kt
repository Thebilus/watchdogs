package com.dedsec.lab.feature.profiler

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pwned Passwords k-anonymity: only the first five characters of the SHA-1 hash
 * leave the device. Matching happens locally.
 */
@Singleton
class HibpClient @Inject constructor(
    private val client: OkHttpClient
) {
    private val rateMutex = kotlinx.coroutines.sync.Mutex()
    @Volatile private var lastEmailCall = 0L

    suspend fun emailBreaches(email: String, apiKey: String): List<String> = withContext(Dispatchers.IO) {
        rateMutex.lock()
        try {
            val now = System.currentTimeMillis()
            val wait = 1_500L - (now - lastEmailCall)
            if (wait > 0) kotlinx.coroutines.delay(wait)
            lastEmailCall = System.currentTimeMillis()
            val request = Request.Builder()
                .url("https://haveibeenpwned.com/api/v3/breachedaccount/${java.net.URLEncoder.encode(email, "UTF-8")}?truncateResponse=true")
                .header("hibp-api-key", apiKey)
                .header("User-Agent", "DedSecLab/1.0")
                .get()
                .build()
            runCatching {
                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        200 -> response.body?.string().orEmpty()
                            .let { com.google.gson.JsonParser.parseString(it).asJsonArray }
                            .map { it.asString }
                        404 -> emptyList()
                        else -> emptyList()
                    }
                }
            }.getOrDefault(emptyList())
        } finally {
            rateMutex.unlock()
        }
    }

    suspend fun rangeCheck(password: String): BreachHashResult = withContext(Dispatchers.IO) {
        if (password.isBlank()) return@withContext BreachHashResult(false, detail = "Empty input")
        val digest = MessageDigest.getInstance("SHA-1")
            .digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it) }
        val prefix = digest.take(5)
        val suffix = digest.drop(5)
        val request = Request.Builder()
            .url("https://api.pwnedpasswords.com/range/$prefix")
            .header("Add-Padding", "true")
            .header("User-Agent", "DedSecLab/1.0")
            .get()
            .build()
        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use BreachHashResult(
                        true,
                        0,
                        0,
                        prefix,
                        "HIBP returned HTTP ${response.code}"
                    )
                }
                val body = response.body?.string().orEmpty()
                var total = 0
                var count = 0
                body.lineSequence().forEach { line ->
                    val parts = line.trim().split(':')
                    if (parts.size == 2) {
                        total++
                        if (parts[0].equals(suffix, ignoreCase = true)) {
                            count = parts[1].trim().toIntOrNull() ?: 0
                        }
                    }
                }
                BreachHashResult(
                    true,
                    count,
                    total,
                    prefix,
                    if (count > 0) "Hash suffix found $count times in the HIBP password corpus."
                    else "No match in the k-anonymity range."
                )
            }
        }.getOrElse {
            BreachHashResult(true, 0, 0, prefix, "HIBP request failed: ${it.message}")
        }
    }
}
