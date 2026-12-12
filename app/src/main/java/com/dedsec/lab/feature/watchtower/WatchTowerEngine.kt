package com.dedsec.lab.feature.watchtower

import android.content.Context
import com.dedsec.lab.core.audit.AuditRepository
import com.dedsec.lab.core.auth.AuthorizationService
import com.dedsec.lab.core.auth.Scope
import com.dedsec.lab.core.db.ModuleStatusDao
import com.dedsec.lab.core.db.ModuleStatusEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WatchTowerEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val discovery: WsDiscovery,
    private val client: OnvifClient,
    private val auth: AuthorizationService,
    private val audit: AuditRepository,
    private val statuses: ModuleStatusDao
) {
    private val sessions = java.util.concurrent.ConcurrentHashMap<String, OnvifSession>()

    suspend fun discover(tokenId: String): List<OnvifDevice> = withContext(Dispatchers.IO) {
        auth.validate(tokenId, Scope.CAMERA)
        audit.append("CAMERA_DISCOVERY", "WS-Discovery probe sent to 239.255.255.250:3702.", "tokenId=$tokenId")
        val devices = discovery.discover()
        statuses.upsert(
            ModuleStatusEntity(
                module = "watchtower",
                lastRun = System.currentTimeMillis(),
                findings = devices.size,
                detail = "${devices.size} ONVIF endpoints discovered"
            )
        )
        audit.append(
            "CAMERA_DISCOVERY_COMPLETE",
            "WS-Discovery complete.",
            "devices=${devices.size};targets=${devices.joinToString(",") { it.xaddr }.take(300)}"
        )
        devices
    }

    suspend fun probe(tokenId: String, device: OnvifDevice): OnvifProbeReport =
        withContext(Dispatchers.IO) {
            auth.validate(tokenId, Scope.CAMERA)
            val timeResponse = client.systemDateAndTime(device.xaddr)
            val anonymous = timeResponse.code in 200..299 && timeResponse.body.contains("GetSystemDateAndTimeResponse")
            val time = tag(timeResponse.body, "UTCDateTime")
            val creds = sessions[device.xaddr]
            val info = if (creds != null) {
                client.deviceInformation(device.xaddr, creds.username, creds.password)
            } else null
            val report = OnvifProbeReport(
                device = device,
                anonymousTime = anonymous,
                deviceTime = time,
                manufacturer = info?.body?.let { tag(it, "Manufacturer") },
                model = info?.body?.let { tag(it, "Model") },
                firmware = info?.body?.let { tag(it, "FirmwareVersion") },
                serial = info?.body?.let { tag(it, "SerialNumber") },
                httpCode = timeResponse.code,
                detail = if (anonymous) {
                    "Device answered GetSystemDateAndTime without authentication."
                } else {
                    "Anonymous device time query was refused (HTTP ${timeResponse.code})."
                }
            )
            audit.append(
                "ONVIF_PROBE",
                "ONVIF probe completed for ${device.address}.",
                "anonymousTime=$anonymous;http=${timeResponse.code};xaddr=${device.xaddr}"
            )
            report
        }

    suspend fun testCredentials(
        tokenId: String,
        device: OnvifDevice,
        maxAttempts: Int = 3
    ): CredentialTestResult = withContext(Dispatchers.IO) {
        auth.validate(tokenId, Scope.CAMERA)
        val dictionary = context.assets.open("default_creds.txt").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }
                .mapNotNull { line ->
                    val split = line.split(':', limit = 2)
                    if (split.size == 2) split[0].ifBlank { "admin" } to split[1] else null
                }.distinct().toList()
        }
        val attempts = mutableListOf<CredentialAttempt>()
        var success: Pair<String, String>? = null
        for ((index, credential) in dictionary.take(maxAttempts).withIndex()) {
            if (index > 0) delay(5_000)
            val (user, pass) = credential
            val response = client.deviceInformation(device.xaddr, user, pass)
            val ok = response.code in 200..299 && response.body.contains("GetDeviceInformationResponse")
            attempts += CredentialAttempt(
                index + 1,
                user,
                ok,
                response.code,
                if (ok) "Authenticated" else "Rejected (HTTP ${response.code})"
            )
            audit.append(
                "ONVIF_CREDENTIAL_TEST",
                "Credential attempt ${index + 1} against ${device.address}.",
                "username=$user;success=$ok;http=${response.code};password=REDACTED"
            )
            if (ok) {
                success = user to pass
                break
            }
        }
        val pair = success
        if (pair != null) {
            val session = buildSession(device, pair.first, pair.second)
            sessions[device.xaddr] = session
            statuses.upsert(
                ModuleStatusEntity(
                    module = "watchtower",
                    lastRun = System.currentTimeMillis(),
                    findings = 1,
                    detail = "AUTH ${device.address} as ${pair.first}"
                )
            )
        }
        CredentialTestResult(
            attempts = attempts,
            success = pair != null,
            username = pair?.first,
            lockedOut = attempts.size >= maxAttempts && pair == null,
            detail = if (pair != null) "Authentication accepted. Session held in memory only."
            else "No default credential accepted in ${attempts.size} attempts."
        )
    }

    private suspend fun buildSession(
        device: OnvifDevice,
        username: String,
        password: String
    ): OnvifSession {
        val caps = client.capabilities(device.xaddr, username, password)
        val media = sectionXaddr(caps.body, "Media")
        val ptz = sectionXaddr(caps.body, "PTZ")
        val profileResponse = media?.let { client.profiles(it, username, password) }
        val profileToken = profileResponse?.body?.let { body ->
            Regex("<(?:[\\w]+:)?Profiles\\b[^>]*\\btoken=\"([^\"]+)\"")
                .find(body)?.groupValues?.getOrNull(1)
        }
        val videoSourceToken = profileResponse?.body?.let { body ->
            Regex("<(?:[\\w]+:)?VideoSourceConfiguration[^>]*token=\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
        }
        val stream = if (media != null && profileToken != null) {
            val response = client.streamUri(media, profileToken, username, password)
            tag(response.body, "Uri")
        } else null
        val authedStream = stream?.let { uri ->
            if ("@" in uri.substringBefore("/", missingDelimiterValue = "")) uri
            else uri.replace("rtsp://", "rtsp://${URLEncoder.encode(username, "UTF-8")}:${URLEncoder.encode(password, "UTF-8")}@")
        }
        return OnvifSession(
            device = device,
            username = username,
            password = password,
            mediaXaddr = media,
            ptzXaddr = ptz,
            profileToken = profileToken,
            videoSourceToken = videoSourceToken,
            streamUri = authedStream
        )
    }

    fun sessionFor(device: OnvifDevice): OnvifSession? = sessions[device.xaddr]

    suspend fun move(
        tokenId: String,
        device: OnvifDevice,
        pan: Float,
        tilt: Float,
        zoom: Float
    ): PtzCommandResult = withContext(Dispatchers.IO) {
        auth.validate(tokenId, Scope.CAMERA)
        val session = sessions[device.xaddr]
            ?: return@withContext PtzCommandResult(false, 401, "No authenticated session. Run the credential check first.")
        val ptz = session.ptzXaddr
        val profile = session.profileToken
        if (ptz == null || profile == null) {
            return@withContext PtzCommandResult(false, 404, "Camera does not advertise PTZ and a media profile.")
        }
        val response = client.continuousMove(ptz, profile, pan, tilt, zoom, session.username, session.password)
        val ok = response.code in 200..299
        audit.append(
            "PTZ_MOVE",
            "PTZ velocity command sent to ${device.address}.",
            "pan=$pan;tilt=$tilt;zoom=$zoom;http=${response.code}"
        )
        PtzCommandResult(ok, response.code, if (ok) "ContinuousMove accepted." else "Camera refused command (HTTP ${response.code}).")
    }

    suspend fun stop(tokenId: String, device: OnvifDevice): PtzCommandResult =
        withContext(Dispatchers.IO) {
            auth.validate(tokenId, Scope.CAMERA)
            val session = sessions[device.xaddr]
                ?: return@withContext PtzCommandResult(false, 401, "No authenticated session.")
            val ptz = session.ptzXaddr ?: return@withContext PtzCommandResult(false, 404, "No PTZ service.")
            val profile = session.profileToken ?: return@withContext PtzCommandResult(false, 404, "No media profile.")
            val response = client.stopPtz(ptz, profile, session.username, session.password)
            PtzCommandResult(response.code in 200..299, response.code, "Stop returned HTTP ${response.code}.")
        }

    suspend fun engagePrivacyMask(tokenId: String, device: OnvifDevice): PrivacyMaskResult =
        withContext(Dispatchers.IO) {
            auth.validate(tokenId, Scope.CAMERA)
            val session = sessions[device.xaddr]
                ?: return@withContext PrivacyMaskResult(false, 401, "No authenticated session.")
            val media = session.mediaXaddr ?: return@withContext PrivacyMaskResult(false, 404, "No media service.")
            val config = session.videoSourceToken ?: return@withContext PrivacyMaskResult(false, 404, "No video source token.")
            val media2 = media.replace("/ver10/", "/ver20/").replace("/media_service", "/media2_service")
            val response = client.setPrivacyMask(media2, config, session.username, session.password)
            val ok = response.code in 200..299 && !response.body.contains("Fault", true)
            audit.append(
                "PRIVACY_MASK_SET",
                "Full-frame privacy mask requested on ${device.address}.",
                "success=$ok;http=${response.code};endpoint=$media2;password=REDACTED"
            )
            PrivacyMaskResult(
                ok,
                response.code,
                if (ok) "Camera accepted the privacy mask." else "Privacy mask refused (HTTP ${response.code})."
            )
        }

    private fun sectionXaddr(xml: String, name: String): String? {
        val section = Regex("<(?:[\\w]+:)?$name>(.*?)</(?:[\\w]+:)?$name>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1) ?: return null
        return Regex("<(?:[\\w]+:)?XAddr>(.*?)</(?:[\\w]+:)?XAddr>", RegexOption.DOT_MATCHES_ALL)
            .find(section)?.groupValues?.getOrNull(1)?.trim()
    }

    private fun tag(xml: String, name: String): String? =
        Regex("<(?:[\\w.-]+:)?$name(?:\\s[^>]*)?>(.*?)</(?:[\\w.-]+:)?$name>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim()
}
