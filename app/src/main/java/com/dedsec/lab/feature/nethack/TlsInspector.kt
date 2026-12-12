package com.dedsec.lab.feature.nethack

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLParameters
import javax.net.ssl.SSLSocket

@Singleton
class TlsInspector @Inject constructor() {
    suspend fun inspect(host: String, port: Int = 443): TlsReport = withContext(Dispatchers.IO) {
        val started = System.nanoTime()
        val socket = SSLContext.getDefault().socketFactory.createSocket() as SSLSocket
        socket.connect(InetSocketAddress(host, port), 4_000)
        socket.soTimeout = 5_000
        val params = socket.sslParameters
        params.serverNames = listOf(javax.net.ssl.SNIHostName(host))
        params.endpointIdentificationAlgorithm = "HTTPS"
        socket.sslParameters = params
        socket.startHandshake()
        try {
            val session = socket.session
            val cert = session.peerCertificates.first() as X509Certificate
            val sans = runCatching { cert.subjectAlternativeNames }
                .getOrNull()
                ?.mapNotNull { entry ->
                    val list = entry as? List<*> ?: return@mapNotNull null
                    val type = (list.getOrNull(0) as? Int) ?: return@mapNotNull null
                    val value = list.getOrNull(1) as? String ?: return@mapNotNull null
                    when (type) {
                        2 -> "DNS:$value"
                        7 -> "IP:$value"
                        else -> value
                    }
                }.orEmpty()
            val days = ((cert.notAfter.time - System.currentTimeMillis()) / (24 * 60 * 60 * 1000L))
            TlsReport(
                host = host,
                address = socket.inetAddress.hostAddress ?: host,
                port = port,
                serverName = (params.serverNames.firstOrNull() as? javax.net.ssl.SNIHostName)?.asciiName ?: host,
                protocol = session.protocol,
                cipher = session.cipherSuite,
                subject = cert.subjectX500Principal.name,
                issuer = cert.issuerX500Principal.name,
                notBefore = format(cert.notBefore.time),
                notAfter = format(cert.notAfter.time),
                sans = sans.take(30),
                serial = cert.serialNumber.toString(16),
                daysRemaining = days,
                handshakeMs = (System.nanoTime() - started) / 1_000_000
            )
        } finally {
            runCatching { socket.close() }
        }
    }

    private fun format(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm 'UTC'", Locale.US).apply {
            java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(time))
}
