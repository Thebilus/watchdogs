package com.dedsec.lab.feature.watchtower

data class OnvifDevice(
    val endpoint: String,
    val xaddr: String,
    val scopes: List<String>,
    val types: String,
    val source: String = "WS-DISCOVERY"
) {
    val address: String get() = runCatching { java.net.URI(xaddr).host }.getOrNull() ?: xaddr
    val label: String
        get() = scopes.firstOrNull { it.contains("name", true) }?.substringAfterLast('/') ?: address
}

data class OnvifProbeReport(
    val device: OnvifDevice,
    val anonymousTime: Boolean,
    val deviceTime: String?,
    val manufacturer: String?,
    val model: String?,
    val firmware: String?,
    val serial: String?,
    val httpCode: Int,
    val detail: String
)

data class CredentialAttempt(
    val index: Int,
    val username: String,
    val success: Boolean,
    val code: Int,
    val detail: String
)

data class CredentialTestResult(
    val attempts: List<CredentialAttempt>,
    val success: Boolean,
    val username: String?,
    val lockedOut: Boolean,
    val detail: String
)

data class OnvifSession(
    val device: OnvifDevice,
    val username: String,
    val password: String,
    val mediaXaddr: String?,
    val ptzXaddr: String?,
    val profileToken: String?,
    val videoSourceToken: String?,
    val streamUri: String?
)

data class PtzCommandResult(val success: Boolean, val code: Int, val detail: String)

data class PrivacyMaskResult(val success: Boolean, val code: Int, val detail: String)
