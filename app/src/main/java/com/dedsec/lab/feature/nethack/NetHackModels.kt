package com.dedsec.lab.feature.nethack

data class PortFinding(
    val port: Int,
    val open: Boolean,
    val service: String,
    val banner: String,
    val latencyMs: Long,
    val cveId: String? = null,
    val cvss: Double = 0.0,
    val cveSummary: String? = null,
    val version: String? = null
)

data class ScanResult(
    val requestedTarget: String,
    val resolvedAddress: String,
    val scanScope: String,
    val startedAt: Long,
    val durationMs: Long,
    val ports: List<PortFinding>,
    val cveCount: Int,
    val scannedPorts: Int
) {
    val openPorts: List<PortFinding> get() = ports.filter { it.open }
    val maxCvss: Double get() = ports.maxOfOrNull { it.cvss } ?: 0.0
}

data class TlsReport(
    val host: String,
    val address: String,
    val port: Int,
    val serverName: String,
    val protocol: String,
    val cipher: String,
    val subject: String,
    val issuer: String,
    val notBefore: String,
    val notAfter: String,
    val sans: List<String>,
    val serial: String,
    val daysRemaining: Long,
    val handshakeMs: Long
)

data class MacVendor(val mac: String, val vendor: String, val known: Boolean)
