package com.dedsec.lab.feature.nethack

import android.content.Context
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class CveEntry(
    val id: String,
    val cvss: Double,
    val service: String,
    val versions: List<String>,
    val summary: String
)

data class CveMatch(
    val id: String,
    val cvss: Double,
    val summary: String,
    val version: String
)

@Singleton
class CveMatcher @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @Volatile
    private var entries: List<CveEntry>? = null

    private fun load(): List<CveEntry> {
        entries?.let { return it }
        val json = context.assets.open("cve.json").bufferedReader().use { it.readText() }
        val root = JsonParser.parseString(json).asJsonObject
        val list = root.getAsJsonArray("cves").map { element ->
            val obj = element.asJsonObject
            CveEntry(
                id = obj.get("id").asString,
                cvss = obj.get("cvss").asDouble,
                service = obj.get("service").asString,
                versions = obj.getAsJsonArray("versions").map { it.asString },
                summary = obj.get("summary").asString
            )
        }.sortedByDescending { it.cvss }
        entries = list
        return list
    }

    fun match(service: String, banner: String, port: Int): CveMatch? {
        val haystack = "$service $banner".lowercase()
        val versions = VERSION_REGEX.findAll(banner).map { it.value }.toList()
        val candidates = load().filter { entry ->
            entry.service.split(" ").all { token -> haystack.contains(token) } ||
                portService(port)?.contains(entry.service, ignoreCase = true) == true
        }
        val exact = candidates.firstOrNull { entry ->
            versions.any { version -> entry.versions.any { known -> version == known || version.startsWith("$known.") } }
        }
        if (exact != null) {
            val version = versions.firstOrNull { version -> exact.versions.any { version.startsWith(it) } } ?: ""
            return CveMatch(exact.id, exact.cvss, exact.summary, version)
        }
        val fuzzy = candidates.firstOrNull { entry ->
            versions.any { version ->
                entry.versions.any { known ->
                    val minLength = minOf(version.length, known.length)
                    if (minLength < 3) false else levenshtein(version.take(minLength), known.take(minLength)) < 3
                }
            }
        }
        return fuzzy?.let {
            CveMatch(it.id, it.cvss, it.summary, versions.firstOrNull().orEmpty())
        }
    }

    fun count(): Int = load().size

    private fun portService(port: Int): String? = when (port) {
        22 -> "openssh ssh"
        21 -> "ftp vsftpd proftpd"
        445 -> "smb"
        3389 -> "rdp"
        80, 8080, 443, 8443 -> "apache httpd nginx tomcat weblogic"
        3306 -> "mysql"
        6379 -> "redis"
        554, 8554 -> "hikvision dahua onvif"
        25 -> "smtp"
        else -> null
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = minOf(
                    dp[j] + 1,
                    dp[j - 1] + 1,
                    prev + if (a[i - 1] == b[j - 1]) 0 else 1
                )
                prev = temp
            }
        }
        return dp[b.length]
    }

    companion object {
        private val VERSION_REGEX = Regex("""\b\d+\.\d+(?:\.\d+)?\b""")
    }
}
