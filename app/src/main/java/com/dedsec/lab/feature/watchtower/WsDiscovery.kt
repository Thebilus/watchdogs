package com.dedsec.lab.feature.watchtower

import android.content.Context
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WsDiscovery @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun discover(timeoutMs: Long = 3_500): List<OnvifDevice> = withContext(Dispatchers.IO) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val lock = wifi?.createMulticastLock("dedsec-wsd")?.apply {
            setReferenceCounted(false)
            runCatching { acquire() }
        }
        val socket = DatagramSocket(null).apply {
            reuseAddress = true
            bind(InetSocketAddress(0))
            soTimeout = 700
        }
        val messageId = UUID.randomUUID().toString()
        val probe = """
            <?xml version="1.0" encoding="UTF-8"?>
            <e:Envelope xmlns:e="http://www.w3.org/2003/05/soap-envelope"
              xmlns:w="http://schemas.xmlsoap.org/ws/2004/08/addressing"
              xmlns:d="http://schemas.xmlsoap.org/ws/2005/04/discovery"
              xmlns:dn="http://www.onvif.org/ver10/network/wsdl">
              <e:Header>
                <w:MessageID>uuid:$messageId</w:MessageID>
                <w:To e:mustUnderstand="true">urn:schemas-xmlsoap-org:ws:2005:04:discovery</w:To>
                <w:Action e:mustUnderstand="true">http://schemas.xmlsoap.org/ws/2005/04/discovery/Probe</w:Action>
              </e:Header>
              <e:Body><d:Probe><d:Types>dn:NetworkVideoTransmitter</d:Types></d:Probe></e:Body>
            </e:Envelope>
        """.trimIndent().toByteArray(Charsets.UTF_8)
        val group = InetAddress.getByName("239.255.255.250")
        val devices = linkedMapOf<String, OnvifDevice>()
        try {
            socket.send(DatagramPacket(probe, probe.size, group, 3702))
            val deadline = System.currentTimeMillis() + timeoutMs
            val buffer = ByteArray(32 * 1024)
            while (System.currentTimeMillis() < deadline) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    socket.receive(packet)
                } catch (_: java.net.SocketTimeoutException) {
                    continue
                }
                val xml = String(packet.data, 0, packet.length, Charsets.UTF_8)
                parse(xml, packet.address.hostAddress ?: "unknown")?.let { device ->
                    devices[device.xaddr] = device
                }
            }
        } finally {
            runCatching { socket.close() }
            lock?.let { runCatching { if (it.isHeld) it.release() } }
        }
        devices.values.toList()
    }

    private fun parse(xml: String, source: String): OnvifDevice? {
        val xaddrs = tag(xml, "XAddrs")?.split(Regex("\\s+"))
            ?.firstOrNull { it.startsWith("http://") || it.startsWith("https://") }
            ?: return null
        val scopes = tag(xml, "Scopes")
            ?.split(Regex("\\s+"))
            ?.filter { it.isNotBlank() }
            .orEmpty()
        return OnvifDevice(
            endpoint = source,
            xaddr = xaddrs,
            scopes = scopes,
            types = tag(xml, "Types").orEmpty()
        )
    }

    private fun tag(xml: String, name: String): String? =
        Regex("<(?:[\\w.-]+:)?$name[^>]*>(.*?)</(?:[\\w.-]+:)?$name>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim()
}
