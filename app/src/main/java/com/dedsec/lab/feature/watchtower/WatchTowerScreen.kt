package com.dedsec.lab.feature.watchtower

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedsec.lab.core.design.Cyan
import com.dedsec.lab.core.design.DedSecButton
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.LoadingGlyph
import com.dedsec.lab.core.design.MatrixGreen
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.Panel
import com.dedsec.lab.core.design.SectionLabel
import com.dedsec.lab.core.design.StatusPill
import com.dedsec.lab.feature.common.DataRow
import com.dedsec.lab.feature.common.ErrorBanner
import com.dedsec.lab.feature.common.InfoBanner
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.TokenStrip
import com.dedsec.lab.feature.common.stamp

@Composable
fun WatchTowerScreen(viewModel: WatchTowerViewModel = hiltViewModel()) {
    val tokens by viewModel.tokens.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    var confirmPrivacy by remember { mutableStateOf(false) }

    if (confirmPrivacy) {
        AlertDialog(
            onDismissRequest = { confirmPrivacy = false },
            containerColor = Color(0xFF121212),
            title = {
                Text("ENGAGE PRIVACY MASK?", style = MaterialTheme.typography.headlineMedium, color = DedSecYellow)
            },
            text = {
                Text(
                    "WD will send an ONVIF Media2 SetMask command to ${ui.selected?.address}. This changes the camera image on the device. It is a protective, reversible action. Confirm only on an authorized camera.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPrivacy = false
                    viewModel.engagePrivacyMask()
                }) { Text("SEND COMMAND", color = DedSecYellow) }
            },
            dismissButton = {
                TextButton(onClick = { confirmPrivacy = false }) { Text("CANCEL", color = Muted) }
            }
        )
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "03 / ONVIF AUDIT",
                "WATCHTOWER",
                "WS-Discovery, anonymous-auth detection, three-credential checks and standard ONVIF PTZ. No exploitation."
            )
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("AUTHORIZATION")
                    Spacer(Modifier.height(8.dp))
                    TokenStrip(tokens, ui.selectedTokenId, viewModel::selectToken)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Discovery and camera commands require a camera-scoped token. Credential tests stop after three attempts with five-second backoff.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item {
            Panel(accent = Cyan, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("WS-DISCOVERY", color = Cyan)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Multicast SOAP Probe → 239.255.255.250:3702. Only ONVIF NetworkVideoTransmitter devices answer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DedSecButton(
                            if (ui.loading) "SCANNING..." else "START DISCOVERY",
                            viewModel::discover,
                            enabled = !ui.loading,
                            filled = true,
                            color = Cyan
                        )
                        if (ui.devices.isNotEmpty()) StatusPill("${ui.devices.size} FOUND", MatrixGreen)
                    }
                    if (ui.loading) {
                        Spacer(Modifier.height(8.dp))
                        LoadingGlyph(ui.loadingLabel)
                    }
                }
            }
        }
        item { ErrorBanner(ui.error) }
        if (ui.devices.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("DISCOVERED ENDPOINTS")
                    ui.devices.forEach { device ->
                        val selected = device.xaddr == ui.selected?.xaddr
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .border(1.dp, if (selected) Cyan else Hairline, CutCornerShape(topEnd = 8.dp))
                                .background(if (selected) Cyan.copy(alpha = 0.06f) else Color.Transparent)
                                .clickable { viewModel.selectDevice(device) }
                                .padding(12.dp)
                        ) {
                            Text(device.label, style = MaterialTheme.typography.titleMedium, color = if (selected) Cyan else MaterialTheme.colorScheme.onSurface)
                            Spacer(Modifier.height(3.dp))
                            Text(device.xaddr, style = MaterialTheme.typography.labelSmall, color = Muted, maxLines = 2)
                        }
                    }
                }
            }
        }
        val device = ui.selected
        if (device != null) {
            item {
                Panel(accent = Cyan, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        SectionLabel("SELECTED DEVICE", color = Cyan)
                        Spacer(Modifier.height(8.dp))
                        Text(device.address, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        DataRow("XADDR", device.xaddr)
                        if (device.scopes.isNotEmpty()) DataRow("SCOPES", device.scopes.joinToString("\n").take(260))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DedSecButton("PROBE AUTH", viewModel::probe, enabled = !ui.loading, color = Cyan)
                            DedSecButton("TEST 3 CREDS", viewModel::testCredentials, enabled = !ui.loading, color = DedSecRed)
                        }
                    }
                }
            }
            val probe = ui.probe
            if (probe != null) {
                item {
                    Panel(accent = if (probe.anonymousTime) DedSecRed else MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ONVIF EXPOSURE", style = MaterialTheme.typography.labelMedium, color = if (probe.anonymousTime) DedSecRed else MatrixGreen)
                                StatusPill(if (probe.anonymousTime) "ANONYMOUS" else "AUTH REQUIRED", if (probe.anonymousTime) DedSecRed else MatrixGreen)
                            }
                            Spacer(Modifier.height(8.dp))
                            DataRow("HTTP", probe.httpCode.toString())
                            DataRow("DEVICE TIME", probe.deviceTime ?: "not returned")
                            DataRow("MANUFACTURER", probe.manufacturer ?: "—")
                            DataRow("MODEL", probe.model ?: "—")
                            DataRow("FIRMWARE", probe.firmware ?: "—")
                            DataRow("SERIAL", probe.serial ?: "—")
                            Spacer(Modifier.height(8.dp))
                            Text(probe.detail, style = MaterialTheme.typography.bodySmall, color = if (probe.anonymousTime) DedSecRed else Muted)
                        }
                    }
                }
            }
            val credential = ui.credential
            if (credential != null) {
                item {
                    Panel(accent = if (credential.success) MatrixGreen else DedSecRed, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionLabel("CREDENTIAL TEST", color = if (credential.success) MatrixGreen else DedSecRed)
                            Spacer(Modifier.height(8.dp))
                            credential.attempts.forEach { attempt ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#${attempt.index} ${attempt.username}", style = MaterialTheme.typography.bodySmall, color = Muted)
                                    Text(attempt.detail, style = MaterialTheme.typography.labelSmall, color = if (attempt.success) MatrixGreen else DedSecRed)
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(credential.detail, style = MaterialTheme.typography.bodySmall, color = if (credential.success) MatrixGreen else DedSecRed)
                        }
                    }
                }
            }
            val session = ui.session
            if (session != null) {
                item {
                    Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionLabel("AUTHENTICATED SESSION")
                            Spacer(Modifier.height(8.dp))
                            DataRow("USER", session.username, DedSecYellow)
                            DataRow("MEDIA", session.mediaXaddr ?: "not advertised")
                            DataRow("PTZ", session.ptzXaddr ?: "not advertised")
                            DataRow("PROFILE", session.profileToken ?: "not advertised")
                            DataRow("VIDEO SOURCE", session.videoSourceToken ?: "not advertised")
                            if (session.streamUri != null) {
                                Spacer(Modifier.height(8.dp))
                                Text("RTSP URI (credentials embedded)", style = MaterialTheme.typography.labelSmall, color = Muted)
                                Spacer(Modifier.height(4.dp))
                                Text(session.streamUri, style = MaterialTheme.typography.labelSmall, color = Cyan, maxLines = 3)
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    "COPY URI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DedSecYellow,
                                    modifier = Modifier.clickable {
                                        clipboard.setText(AnnotatedString(session.streamUri))
                                    }
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Text("PTZ CONTINUOUS MOVE", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
                            Spacer(Modifier.height(6.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PtzButton("←", Modifier.weight(1f)) { viewModel.move(-0.6f, 0f, 0f) }
                                PtzButton("↑", Modifier.weight(1f)) { viewModel.move(0f, 0.6f, 0f) }
                                PtzButton("↓", Modifier.weight(1f)) { viewModel.move(0f, -0.6f, 0f) }
                                PtzButton("→", Modifier.weight(1f)) { viewModel.move(0.6f, 0f, 0f) }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DedSecButton("ZOOM +", { viewModel.move(0f, 0f, 0.6f) })
                                DedSecButton("ZOOM −", { viewModel.move(0f, 0f, -0.6f) })
                                DedSecButton("STOP", viewModel::stop, color = DedSecRed)
                            }
                            ui.ptz?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(it.detail, style = MaterialTheme.typography.labelSmall, color = if (it.success) MatrixGreen else DedSecRed)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(
                                "PRIVACY MASK · PROTECTIVE ACTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = DedSecRed,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Sends the standard ONVIF Media2 SetMask polygon. Requires a camera that advertises Media2 mask support. The real camera response is shown below.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Muted
                            )
                            Spacer(Modifier.height(6.dp))
                            DedSecButton("ENGAGE PRIVACY MASK", { confirmPrivacy = true }, color = DedSecRed)
                            ui.privacy?.let {
                                Spacer(Modifier.height(6.dp))
                                Text(it.detail, style = MaterialTheme.typography.bodySmall, color = if (it.success) MatrixGreen else DedSecRed)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                InfoBanner("Select a discovered endpoint. Credential tests use the bundled 62-pair default list and never exploit a service.")
            }
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("BOUNDARY")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "This module does not attempt code execution, firmware changes, stream hijacking or denial of service. A privacy mask is the only state change, and it protects the scene.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PtzButton(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .border(1.dp, Hairline)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.titleLarge, color = DedSecYellow)
    }
}
