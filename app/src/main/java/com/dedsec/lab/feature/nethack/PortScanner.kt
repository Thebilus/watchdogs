package com.dedsec.lab.feature.nethack

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.system.measureTimeMillis

@Singleton
class PortScanner @Inject constructor(
    private val cveMatcher: CveMatcher
) {
    companion object {
        val COMMON_PORTS = listOf(
            21, 22, 23, 25, 53, 80, 110, 111, 135, 139, 143, 443, 445, 512, 513, 514,
            873, 993, 995, 1433, 1521, 1723, 1883, 2375, 3306, 3389, 5060, 5432, 5555,
            5900, 6379, 7547, 8000, 8080, 8081, 8443, 8554, 8888, 9100, 3702, 49152
        )
    }

    suspend fun scan(
        target: String,
        ports: List<Int> = COMMON_PORTS,
        concurrency: Int = 64
    ): ScanResult = withContext(Dispatchers.IO) {
        val started = System.currentTimeMillis()
        val address = InetAddress.getByName(target)
        val lan = address.isSiteLocalAddress || address.isLoopbackAddress || address.isLinkLocalAddress
        val connectTimeout = if (lan) 300 else 1_500
        val readTimeout = if (lan) 300 else 2_000
        val semaphore = Semaphore(concurrency)
        var scanResult: ScanResult? = null
        val elapsed = measureTimeMillis {
            val findings = coroutineScope {
                ports.map { port ->
                    async {
                        semaphore.withPermit {
                            probe(address, port, connectTimeout, readTimeout)
                        }
                    }
                }.awaitAll()
            }.sortedBy { it.port }
            val open = findings.filter { it.open }
            scanResult = ScanResult(
                requestedTarget = target,
                resolvedAddress = address.hostAddress ?: target,
                scanScope = if (lan) "LAN / ADAPTIVE 300ms" else "WAN / ADAPTIVE 2s",
                startedAt = started,
                durationMs = 0,
                ports = findings,
                cveCount = open.count { it.cveId != null },
                scannedPorts = ports.size
            )
        }
        scanResult?.copy(durationMs = elapsed) ?: error("Scan failed")
    }

    private fun probe(
        address: InetAddress,
        port: Int,
        connectTimeout: Int,
        readTimeout: Int
    ): PortFinding {
        val started = System.nanoTime()
        val socket = Socket()
        return try {
            socket.connect(InetSocketAddress(address, port), connectTimeout)
            socket.soTimeout = readTimeout
            val service = serviceName(port)
            val banner = grabBanner(socket, port, address)
            val version = Regex("""\b\d+\.\d+(?:\.\d+)?\b""").find(banner)?.value
            val cve = if (banner.isNotBlank() || service.isNotBlank()) {
                cveMatcher.match(service, banner, port)
            } else null
            PortFinding(
                port = port,
                open = true,
                service = service,
                banner = banner.replace(Regex("\\s+"), " ").take(180),
                latencyMs = (System.nanoTime() - started) / 1_000_000,
                cveId = cve?.id,
                cvss = cve?.cvss ?: 0.0,
                cveSummary = cve?.summary,
                version = cve?.version ?: version
            )
        } catch (_: SocketTimeoutException) {
            PortFinding(port, false, serviceName(port), "", (System.nanoTime() - started) / 1_000_000)
        } catch (_: Exception) {
            PortFinding(port, false, serviceName(port), "", (System.nanoTime() - started) / 1_000_000)
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun grabBanner(socket: Socket, port: Int, address: InetAddress): String {
        if (port in listOf(80, 8000, 8080, 8081, 8888)) {
            runCatching {
                socket.getOutputStream().write(
                    "HEAD / HTTP/1.0\r\nHost: ${address.hostAddress}\r\nUser-Agent: DedSecLab/1.0\r\n\r\n"
                        .toByteArray()
                )
                socket.getOutputStream().flush()
            }
        }
        if (port in listOf(554, 8554)) {
            runCatching {
                socket.getOutputStream().write(
                    "OPTIONS rtsp://${address.hostAddress}:$port RTSP/1.0\r\nCSeq: 1\r\nUser-Agent: DedSecLab/1.0\r\n\r\n"
                        .toByteArray()
                )
                socket.getOutputStream().flush()
            }
        }
        val buffer = ByteArray(512)
        val read = runCatching { socket.getInputStream().read(buffer) }.getOrDefault(-1)
        if (read <= 0) return ""
        return String(buffer, 0, read, Charsets.ISO_8859_1)
    }

    fun serviceName(port: Int): String = when (port) {
        21 -> "FTP"
        22 -> "SSH"
        23 -> "TELNET"
        25 -> "SMTP"
        53 -> "DNS"
        80 -> "HTTP"
        110 -> "POP3"
        111 -> "RPC"
        135 -> "MSRPC"
        139 -> "NETBIOS"
        143 -> "IMAP"
        443 -> "HTTPS"
        445 -> "SMB"
        512 -> "REXEC"
        513 -> "RLOGIN"
        514 -> "RSH"
        873 -> "RSYNC"
        993 -> "IMAPS"
        995 -> "POP3S"
        1433 -> "MSSQL"
        1521 -> "ORACLE"
        1723 -> "PPTP"
        1883 -> "MQTT"
        2375 -> "DOCKER"
        3306 -> "MYSQL"
        3389 -> "RDP"
        5060 -> "SIP"
        5432 -> "POSTGRES"
        5555 -> "ADB"
        5900 -> "VNC"
        6379 -> "REDIS"
        7547 -> "TR-069"
        8000, 8080, 8081, 8888 -> "HTTP-ALT"
        8443 -> "HTTPS-ALT"
        8554 -> "RTSP"
        9100 -> "PRINTER"
        3702 -> "WS-DISCOVERY"
        else -> "UNKNOWN"
    }
}
