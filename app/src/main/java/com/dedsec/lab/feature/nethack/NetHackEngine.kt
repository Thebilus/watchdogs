package com.dedsec.lab.feature.nethack

import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.Scope
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.ModuleStatusEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetHackEngine @Inject constructor(
    private val scanner: PortScanner,
    private val tls: TlsInspector,
    private val auth: AuthorizationService,
    private val audit: AuditRepository,
    private val statuses: ModuleStatusDao,
    private val oui: OuiDatabase
) {
    suspend fun scan(tokenId: String, target: String, concurrency: Int): ScanResult =
        withContext(Dispatchers.IO) {
            val context = auth.validate(tokenId, Scope.NETWORK, expectedTarget = target)
            audit.append(
                "NETWORK_SCAN_START",
                "Authorized TCP scan started against ${context.target}.",
                "tokenId=$tokenId;concurrency=$concurrency"
            )
            val result = scanner.scan(target, concurrency = concurrency)
            statuses.upsert(
                ModuleStatusEntity(
                    module = "nethack",
                    lastRun = System.currentTimeMillis(),
                    findings = result.openPorts.size,
                    detail = "${result.requestedTarget} / ${result.openPorts.size} open"
                )
            )
            audit.append(
                "NETWORK_SCAN_COMPLETE",
                "TCP scan complete for ${result.resolvedAddress}.",
                "open=${result.openPorts.size};cves=${result.cveCount};duration=${result.durationMs}ms"
            )
            result
        }

    suspend fun inspectTls(tokenId: String, target: String, port: Int = 443): TlsReport =
        withContext(Dispatchers.IO) {
            auth.validate(tokenId, Scope.NETWORK, expectedTarget = target)
            val report = tls.inspect(target, port)
            audit.append(
                "TLS_INSPECT",
                "TLS ClientHello sent to ${report.host}:${report.port}.",
                "sni=${report.serverName};protocol=${report.protocol};issuer=${report.issuer}"
            )
            report
        }

    fun lookupMac(mac: String): MacVendor = oui.lookup(mac)
}
