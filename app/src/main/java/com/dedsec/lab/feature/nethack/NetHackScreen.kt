package com.dedsec.lab.feature.nethack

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.dedsec.lab.feature.common.LabInput
import com.dedsec.lab.feature.common.LabTabs
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.TokenStrip

@Composable
fun NetHackScreen(viewModel: NetHackViewModel = hiltViewModel()) {
    val tokens by viewModel.tokens.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    var showClosed by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "02 / ROOTLESS NETWORK",
                "NETHACK",
                "Real TCP connects, service banners, offline CVE matching and a real TLS ClientHello."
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
                        "NETHACK enforces an exact target match. If the token authorizes 192.168.1.10, the scanner refuses any other host.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item {
            Panel(accent = MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("TARGET")
                    Spacer(Modifier.height(8.dp))
                    LabInput(
                        label = "Authorized IP or hostname",
                        value = ui.target,
                        onValueChange = viewModel::setTarget,
                        placeholder = "192.168.1.10"
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("CONCURRENCY", style = MaterialTheme.typography.labelSmall, color = Muted)
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(64, 128, 256).forEach { count ->
                            val active = ui.concurrency == count
                            Box(
                                Modifier
                                    .border(1.dp, if (active) MatrixGreen else Hairline)
                                    .background(if (active) MatrixGreen.copy(alpha = 0.10f) else Color.Transparent)
                                    .clickable { viewModel.setConcurrency(count) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    "$count",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (active) MatrixGreen else Muted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DedSecButton(
                            if (ui.loading) "RUNNING..." else "TCP SWEEP",
                            viewModel::scan,
                            enabled = !ui.loading,
                            filled = true,
                            color = MatrixGreen,
                            modifier = Modifier.weight(1f)
                        )
                        DedSecButton(
                            "TLS CLIENTHELLO",
                            viewModel::inspectTls,
                            enabled = !ui.loading,
                            color = Cyan
                        )
                    }
                    if (ui.loading) {
                        Spacer(Modifier.height(8.dp))
                        LoadingGlyph(ui.loadingLabel)
                    }
                }
            }
        }
        item { ErrorBanner(ui.error) }
        item {
            LabTabs(listOf("PORTS / CVE", "TLS / SNI", "MAC / OUI"), ui.tab, viewModel::setTab)
        }
        when (ui.tab) {
            0 -> {
                val scan = ui.scan
                if (scan == null) {
                    item { InfoBanner("Run a TCP sweep to query ${PortScanner.COMMON_PORTS.size} common ports. Closed ports are hidden by default.") }
                } else {
                    item {
                        Panel(accent = if (scan.cveCount > 0) DedSecRed else MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    StatusPill(scan.scanScope, MatrixGreen)
                                    StatusPill("${scan.durationMs}ms", Muted)
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(scan.resolvedAddress, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text("${scan.scannedPorts} ports probed · ${scan.openPorts.size} open · ${scan.cveCount} CVE matches", style = MaterialTheme.typography.bodySmall, color = Muted)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill("${scan.openPorts.size} OPEN", MatrixGreen)
                                    StatusPill("CVSS ${"%.1f".format(scan.maxCvss)}", if (scan.maxCvss > 0) DedSecRed else Muted)
                                    StatusPill("OFFLINE CVE", Cyan)
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            SectionLabel("TERMINAL FEED", Modifier.weight(1f))
                            Text(
                                if (showClosed) "HIDE CLOSED" else "SHOW CLOSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = DedSecYellow,
                                modifier = Modifier.clickable { showClosed = !showClosed }
                            )
                        }
                    }
                    item {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF070907))
                                .border(1.dp, MatrixGreen.copy(alpha = 0.25f))
                                .padding(10.dp)
                        ) {
                            val shown = if (showClosed) scan.ports else scan.ports.filter { it.open }
                            if (shown.isEmpty()) {
                                Text("No open ports in the common set.", style = MaterialTheme.typography.bodySmall, color = Dim)
                            }
                            shown.forEach { finding -> PortLine(finding) }
                        }
                    }
                }
            }
            1 -> {
                item {
                    if (ui.tls == null) {
                        InfoBanner("The TLS inspector opens a real TLS socket, sets SNI and reads the live certificate. It does not decrypt other applications' traffic.")
                    } else {
                        val tls = ui.tls!!
                        Panel(accent = Cyan, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("HANDSHAKE COMPLETE", style = MaterialTheme.typography.labelMedium, color = Cyan)
                                    StatusPill("${tls.handshakeMs}ms", Cyan)
                                }
                                Spacer(Modifier.height(10.dp))
                                DataRow("SNI SENT", tls.serverName, Cyan)
                                DataRow("RESOLVED IP", tls.address)
                                DataRow("PROTOCOL", tls.protocol, MatrixGreen)
                                DataRow("CIPHER", tls.cipher)
                                DataRow("SUBJECT", tls.subject)
                                DataRow("ISSUER", tls.issuer)
                                DataRow("VALID FROM", tls.notBefore)
                                DataRow("VALID UNTIL", tls.notAfter, if (tls.daysRemaining < 30) DedSecRed else MatrixGreen)
                                DataRow("DAYS LEFT", tls.daysRemaining.toString(), if (tls.daysRemaining < 30) DedSecRed else MatrixGreen)
                                DataRow("SERIAL", tls.serial)
                                Spacer(Modifier.height(10.dp))
                                Text("SUBJECT ALTERNATIVE NAMES", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
                                Spacer(Modifier.height(5.dp))
                                tls.sans.forEach { san ->
                                    Text("▸ $san", style = MaterialTheme.typography.bodySmall, color = Muted)
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                item {
                    Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SectionLabel("OFFLINE OUI LOOKUP")
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Android does not expose the ARP table to non-root apps, so this field accepts a MAC you observed on your authorized network. The lookup is local.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Muted
                            )
                            Spacer(Modifier.height(10.dp))
                            LabInput(
                                label = "MAC address",
                                value = ui.macInput,
                                onValueChange = viewModel::setMac,
                                placeholder = "B8:27:EB:AA:BB:CC"
                            )
                            Spacer(Modifier.height(8.dp))
                            DedSecButton("LOOKUP VENDOR", viewModel::lookupMac, filled = true)
                            val vendor = ui.macVendor
                            if (vendor != null) {
                                Spacer(Modifier.height(12.dp))
                                DataRow("MAC", vendor.mac)
                                DataRow("VENDOR", vendor.vendor, if (vendor.known) MatrixGreen else DedSecRed)
                                DataRow("SOURCE", "BUNDLED IEEE OUI TABLE")
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "A MAC identifies a network interface, not a person. Randomized MAC addresses make this signal unreliable.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Dim
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PortLine(finding: PortFinding) {
    val color = when {
        finding.cveId != null -> DedSecRed
        finding.open && finding.port in listOf(23, 21, 445, 3389, 5900, 7547, 2375, 5555) -> DedSecYellow
        finding.open -> MatrixGreen
        else -> Dim
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (finding.open) "OPEN " else "CLOSED",
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            Text(
                finding.port.toString().padStart(5, ' '),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB8FFB8)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                finding.service,
                style = MaterialTheme.typography.bodySmall,
                color = color,
                modifier = Modifier.width(86.dp)
            )
            Text(
                "${finding.latencyMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = Dim
            )
        }
        if (finding.banner.isNotBlank()) {
            Text(
                "  ↳ ${finding.banner}",
                style = MaterialTheme.typography.labelSmall,
                color = Muted,
                maxLines = 2
            )
        }
        if (finding.cveId != null) {
            Text(
                "  ⚠ ${finding.cveId} CVSS ${finding.cvss} — ${finding.cveSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = DedSecRed,
                maxLines = 3
            )
        }
    }
}
