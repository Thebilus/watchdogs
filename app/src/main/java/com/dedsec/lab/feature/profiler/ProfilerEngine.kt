package com.dedsec.lab.feature.profiler

import android.content.Context
import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.Scope
import com.dedsec.lab.core.crypto.SecurePrefs
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.ModuleStatusEntity
import com.dedsec.lab.core.net.DoH
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import kotlin.system.measureTimeMillis

@Singleton
class ProfilerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttp: OkHttpClient,
    private val catalog: SiteCatalog,
    private val hibp: HibpClient,
    private val phone: PhoneIntelService,
    private val auth: AuthorizationService,
    private val audit: AuditRepository,
    private val statuses: ModuleStatusDao,
    private val securePrefs: SecurePrefs
) {
    private val dohClient: OkHttpClient by lazy {
        runCatching { DoH.client(okHttp) }.getOrElse { okHttp }
            .newBuilder()
            .callTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    suspend fun profile(
        tokenId: String,
        input: String,
        type: ProfileInputType,
        hibpProbe: String? = null,
        onProgress: (Int, Int, String) -> Unit = { _, _, _ -> }
    ): ProfileReport = withContext(Dispatchers.IO) {
        val authorized = auth.validate(tokenId, Scope.OSINT)
        val started = System.currentTimeMillis()
        var report: ProfileReport
        val elapsed = measureTimeMillis {
            report = when (type) {
                ProfileInputType.USERNAME -> usernameReport(authorized.target, input, onProgress)
                ProfileInputType.EMAIL -> emailReport(authorized.target, input, hibpProbe)
                ProfileInputType.PHONE -> phoneReport(authorized.target, input)
            }
        }
        report = report.copy(elapsedMs = elapsed, syncedAt = System.currentTimeMillis())
        statuses.upsert(
            ModuleStatusEntity(
                module = "profiler",
                lastRun = System.currentTimeMillis(),
                findings = report.found.size,
                detail = "${report.type.name}: ${report.input}"
            )
        )
        audit.append(
            "OSINT_COMPLETE",
            "Profiler completed for ${report.input}.",
            "type=${report.type};found=${report.found.size};maybe=${report.maybe.size};score=${report.exposureScore};elapsed=${elapsed}ms;tokenId=$tokenId"
        )
        report
    }

    private suspend fun usernameReport(
        authorizationTarget: String,
        username: String,
        onProgress: (Int, Int, String) -> Unit
    ): ProfileReport {
        val clean = username.trim().removePrefix("@")
        if (clean.isBlank()) throw IllegalArgumentException("Username is empty")
        val sites = catalog.sites()
        val semaphore = Semaphore(32)
        val encoded = URLEncoder.encode(clean, "UTF-8")
        var completed = 0
        val results = coroutineScope {
            sites.map { site ->
                async {
                    semaphore.withPermit {
                        val result = probeSite(site, encoded)
                        completed++
                        onProgress(completed, sites.size, site.name)
                        result
                    }
                }
            }.awaitAll()
        }
        val found = results.count { it.state == ProbeState.FOUND }
        val maybe = results.count { it.state == ProbeState.MAYBE }
        val risky = results.count {
            it.state == ProbeState.FOUND && it.category in setOf("PAYMENTS", "SHOP", "SECURITY")
        }
        val score = min(100, found * 7 + maybe * 2 + risky * 6)
        return ProfileReport(
            input = clean,
            type = ProfileInputType.USERNAME,
            results = results.sortedWith(compareBy({ it.state.ordinal }, { -it.site.length })),
            exposureScore = score,
            scanned = sites.size,
            authorizationTarget = authorizationTarget
        )
    }

    private fun probeSite(site: SiteTemplate, encodedUsername: String): SiteProbeResult {
        val url = site.template.replace("{}", encodedUsername)
        val started = System.nanoTime()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DedSecLab/1.0")
            .header("Accept", "text/html,application/xhtml+xml")
            .get()
            .build()
        return runCatching {
            dohClient.newCall(request).execute().use { response ->
                val latency = (System.nanoTime() - started) / 1_000_000
                val body = if (response.isSuccessful || site.marker != null) {
                    response.peekBody(96_000).string()
                } else ""
                val markerMatch = site.marker?.let { body.contains(it, ignoreCase = true) }
                val state = when {
                    markerMatch == true -> ProbeState.FOUND
                    markerMatch == false -> ProbeState.NOT_FOUND
                    response.code in site.notFoundCodes -> ProbeState.NOT_FOUND
                    response.code in 200..299 -> ProbeState.FOUND
                    response.code in site.maybeCodes -> ProbeState.MAYBE
                    response.code in 300..399 -> ProbeState.MAYBE
                    else -> ProbeState.ERROR
                }
                SiteProbeResult(
                    site = site.name,
                    category = site.category,
                    url = url,
                    state = state,
                    httpCode = response.code,
                    latencyMs = latency,
                    detail = if (state == ProbeState.MAYBE) "HTTP ${response.code}; response is ambiguous" else "HTTP ${response.code}"
                )
            }
        }.getOrElse { throwable ->
            SiteProbeResult(
                site = site.name,
                category = site.category,
                url = url,
                state = ProbeState.ERROR,
                httpCode = null,
                latencyMs = (System.nanoTime() - started) / 1_000_000,
                detail = throwable.message ?: "network error"
            )
        }
    }

    private suspend fun emailReport(
        authorizationTarget: String,
        email: String,
        hibpProbe: String?
    ): ProfileReport {
        val clean = email.trim().lowercase()
        require("@" in clean && clean.substringAfter("@").contains(".")) { "Enter a valid email address" }
        val local = clean.substringBefore("@")
        val domain = clean.substringAfter("@")
        val pieces = local.split('.', '_', '-').filter { it.isNotBlank() }
        val usernameCandidates = buildList {
            add(local)
            add(pieces.joinToString(""))
            add(pieces.joinToString("_"))
            add(pieces.joinToString("."))
            if (pieces.size > 1) {
                add("${pieces.first().first()}${pieces.drop(1).joinToString("")}")
                add("${pieces.first()}${pieces.last().first()}")
            }
        }.filter { it.length in 3..32 }.distinct().take(8)
        val hibpResult = hibpProbe?.let { hibp.rangeCheck(it) } ?: BreachHashResult(
            false,
            detail = "Add a password probe to run the k-anonymity range check."
        )
        val emailBreaches = checkEmailBreaches(clean)
        val score = min(
            100,
            usernameCandidates.size * 4 +
                emailBreaches.size * 12 +
                if (hibpResult.occurrences > 0) 30 else 0
        )
        val nodes = mutableListOf(
            GraphNode("root", clean, "ROOT"),
            GraphNode("domain", domain, "DOMAIN")
        )
        val edges = mutableListOf(GraphEdge("root", "domain"))
        usernameCandidates.forEachIndexed { index, candidate ->
            nodes += GraphNode("hint-$index", candidate, "HINT")
            edges += GraphEdge("root", "hint-$index")
        }
        emailBreaches.forEachIndexed { index, breach ->
            nodes += GraphNode("breach-$index", breach, "BREACH")
            edges += GraphEdge("root", "breach-$index")
        }
        val result = ProfileReport(
            input = clean,
            type = ProfileInputType.EMAIL,
            emailIntel = EmailIntel(
                email = clean,
                usernames = usernameCandidates,
                domain = domain,
                breach = hibpResult,
                hashibApiConfigured = securePrefs.has("hibp_api_key"),
                breaches = emailBreaches
            ),
            exposureScore = score,
            scanned = 1,
            authorizationTarget = authorizationTarget
        )
        return result.copy(results = emptyList())
    }

    private suspend fun checkEmailBreaches(email: String): List<String> {
        val key = securePrefs.get("hibp_api_key") ?: return emptyList()
        return hibp.emailBreaches(email, key)
    }

    private suspend fun phoneReport(authorizationTarget: String, raw: String): ProfileReport {
        val intel = phone.inspect(raw)
        val score = if (!intel.valid) 0 else 35
        return ProfileReport(
            input = raw,
            type = ProfileInputType.PHONE,
            phoneIntel = intel,
            exposureScore = score,
            scanned = 1,
            authorizationTarget = authorizationTarget
        )
    }

    suspend fun logPivot(from: String, to: String, branch: String) {
        audit.append(
            "PIVOT",
            "Pivot from $from to $to.",
            "branch=$branch"
        )
    }

    fun hibpKeyConfigured(): Boolean = securePrefs.has("hibp_api_key")

    fun saveHibpApiKey(key: String) {
        if (key.isBlank()) securePrefs.remove("hibp_api_key") else securePrefs.put("hibp_api_key", key.trim())
    }
}
