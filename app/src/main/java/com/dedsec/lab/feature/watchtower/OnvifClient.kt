package com.dedsec.lab.feature.watchtower

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val SOAP = "http://www.w3.org/2003/05/soap-envelope"
private const val TT = "http://www.onvif.org/ver10/schema"
private const val TRT = "http://www.onvif.org/ver10/media/wsdl"
private const val TR2 = "http://www.onvif.org/ver20/media/wsdl"
private const val TPTZ = "http://www.onvif.org/ver20/ptz/wsdl"
private const val TDNS = "http://www.onvif.org/ver10/device/wsdl"

data class SoapResponse(val code: Int, val body: String, val server: String?)

@Singleton
class OnvifClient @Inject constructor(
    private val okHttp: OkHttpClient
) {
    suspend fun systemDateAndTime(xaddr: String): SoapResponse = call(
        xaddr,
        "$TDNS/GetSystemDateAndTime",
        "<GetSystemDateAndTime xmlns=\"$TDNS\"/>"
    )

    suspend fun deviceInformation(xaddr: String, username: String, password: String): SoapResponse = call(
        xaddr,
        "$TDNS/GetDeviceInformation",
        "<GetDeviceInformation xmlns=\"$TDNS\"/>",
        username,
        password
    )

    suspend fun capabilities(xaddr: String, username: String, password: String): SoapResponse = call(
        xaddr,
        "$TDNS/GetCapabilities",
        "<GetCapabilities xmlns=\"$TDNS\"><Category>All</Category></GetCapabilities>",
        username,
        password
    )

    suspend fun profiles(mediaXaddr: String, username: String, password: String): SoapResponse = call(
        mediaXaddr,
        "$TRT/GetProfiles",
        "<GetProfiles xmlns=\"$TRT\"/>",
        username,
        password
    )

    suspend fun streamUri(
        mediaXaddr: String,
        profileToken: String,
        username: String,
        password: String
    ): SoapResponse = call(
        mediaXaddr,
        "$TRT/GetStreamUri",
        """
        <GetStreamUri xmlns="$TRT" xmlns:tt="$TT">
          <StreamSetup>
            <tt:Stream>RTP-Unicast</tt:Stream>
            <tt:Transport><tt:Protocol>RTSP</tt:Protocol></tt:Transport>
          </StreamSetup>
          <ProfileToken>$profileToken</ProfileToken>
        </GetStreamUri>
        """.trimIndent(),
        username,
        password
    )

    suspend fun continuousMove(
        ptzXaddr: String,
        profileToken: String,
        pan: Float,
        tilt: Float,
        zoom: Float,
        username: String,
        password: String
    ): SoapResponse = call(
        ptzXaddr,
        "$TPTZ/ContinuousMove",
        """
        <ContinuousMove xmlns="$TPTZ" xmlns:tt="$TT">
          <ProfileToken>$profileToken</ProfileToken>
          <Velocity>
            <tt:PanTilt x="$pan" y="$tilt"/>
            <tt:Zoom x="$zoom"/>
          </Velocity>
        </ContinuousMove>
        """.trimIndent(),
        username,
        password
    )

    suspend fun stopPtz(
        ptzXaddr: String,
        profileToken: String,
        username: String,
        password: String
    ): SoapResponse = call(
        ptzXaddr,
        "$TPTZ/Stop",
        """
        <Stop xmlns="$TPTZ">
          <ProfileToken>$profileToken</ProfileToken>
          <PanTilt>true</PanTilt>
          <Zoom>true</Zoom>
        </Stop>
        """.trimIndent(),
        username,
        password
    )

    suspend fun setPrivacyMask(
        media2Xaddr: String,
        configurationToken: String,
        username: String,
        password: String
    ): SoapResponse = call(
        media2Xaddr,
        "$TR2/SetMask",
        """
        <SetMask xmlns="$TR2" xmlns:tt="$TT">
          <Mask>
            <ConfigurationToken>$configurationToken</ConfigurationToken>
            <Polygon>
              <tt:Point x="-0.95" y="-0.95"/>
              <tt:Point x="-0.95" y="0.95"/>
              <tt:Point x="0.95" y="0.95"/>
              <tt:Point x="0.95" y="-0.95"/>
            </Polygon>
            <Type>Pixelated</Type>
          </Mask>
        </SetMask>
        """.trimIndent(),
        username,
        password
    )

    private suspend fun call(
        url: String,
        action: String,
        body: String,
        username: String? = null,
        password: String? = null
    ): SoapResponse = withContext(Dispatchers.IO) {
        val security = if (username != null && password != null) wsSecurity(username, password) else ""
        val envelope = """<?xml version="1.0" encoding="UTF-8"?>
            <s:Envelope xmlns:s="$SOAP">
              <s:Header>$security</s:Header>
              <s:Body>$body</s:Body>
            </s:Envelope>""".trimIndent()
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/soap+xml; charset=utf-8; action=\"$action\"")
            .post(envelope.toRequestBody("application/soap+xml".toMediaType()))
            .build()
        val first = okHttp.newCall(request).execute()
        val firstBody = first.use { response ->
            if (response.code == 401 && username != null && password != null) {
                val challenge = response.header("WWW-Authenticate").orEmpty()
                val retry = request.newBuilder()
                    .header("Authorization", authorizationHeader(challenge, username, password, url))
                    .build()
                okHttp.newCall(retry).execute().use { second ->
                    return@withContext SoapResponse(second.code, second.body?.string().orEmpty(), second.header("Server"))
                }
            }
            SoapResponse(response.code, response.body?.string().orEmpty(), response.header("Server"))
        }
        firstBody
    }

    private fun wsSecurity(username: String, password: String): String {
        val nonce = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        val created = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())
        val digest = Base64.encodeToString(
            MessageDigest.getInstance("SHA-1").digest(nonce + created.toByteArray() + password.toByteArray()),
            Base64.NO_WRAP
        )
        val nonce64 = Base64.encodeToString(nonce, Base64.NO_WRAP)
        return """
            <Security s:mustUnderstand="1" xmlns="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd">
              <UsernameToken>
                <Username>$username</Username>
                <Password Type="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest">$digest</Password>
                <Nonce EncodingType="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary">$nonce64</Nonce>
                <Created xmlns="http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd">$created</Created>
              </UsernameToken>
            </Security>
        """.trimIndent()
    }

    private fun authorizationHeader(challenge: String, username: String, password: String, url: String): String {
        if (!challenge.startsWith("Digest", ignoreCase = true)) {
            return Credentials.basic(username, password)
        }
        val params = Regex("""(\w+)="([^"]*)"""").findAll(challenge).associate {
            it.groupValues[1].lowercase() to it.groupValues[2]
        }
        val realm = params["realm"].orEmpty()
        val nonce = params["nonce"].orEmpty()
        val qop = params["qop"]
        val opaque = params["opaque"]
        val algorithm = params["algorithm"] ?: "MD5"
        val uri = runCatching { java.net.URI(url).rawPath.ifBlank { "/" } }.getOrDefault("/")
        val ha1 = md5("$username:$realm:$password")
        val ha2 = md5("POST:$uri")
        val nc = "00000001"
        val cnonce = UUID.randomUUID().toString().replace("-", "").take(16)
        val response = if (qop != null) md5("$ha1:$nonce:$nc:$cnonce:${qop.split(',')[0]}:$ha2") else md5("$ha1:$nonce:$ha2")
        return buildString {
            append("Digest username=\"$username\", realm=\"$realm\", nonce=\"$nonce\", uri=\"$uri\", response=\"$response\", algorithm=$algorithm")
            if (qop != null) append(", qop=${qop.split(',')[0]}, nc=$nc, cnonce=\"$cnonce\"")
            if (opaque != null) append(", opaque=\"$opaque\"")
        }
    }

    private fun md5(value: String): String =
        MessageDigest.getInstance("MD5").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}
