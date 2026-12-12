package com.dedsec.lab.feature.profiler

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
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
import com.dedsec.lab.core.design.ScoreBar
import com.dedsec.lab.core.design.SectionLabel
import com.dedsec.lab.core.design.StatusPill
import com.dedsec.lab.feature.common.DataRow
import com.dedsec.lab.feature.common.ErrorBanner
import com.dedsec.lab.feature.common.InfoBanner
import com.dedsec.lab.feature.common.LabInput
import com.dedsec.lab.feature.common.LabTabs
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.ShareFile
import com.dedsec.lab.feature.common.TokenStrip
import com.dedsec.lab.feature.common.stamp
import com.dedsec.lab.feature.common.sharePdf

@Composable
fun ProfilerScreen(
    onPivot: (String) -> Unit,
    viewModel: ProfilerViewModel = hiltViewModel()
) {
    val tokens by viewModel.tokens.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.inspectFace(uri)
    }
    val report = ui.report

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "01 / CHAIN OSINT",
                "THE PROFILER",
                "Username enumeration with a bundled site catalog, privacy-preserving breach checks and an offline phone parser."
            )
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("AUTHORIZATION")
                    Spacer(Modifier.height(8.dp))
                    TokenStrip(tokens, ui.selectedTokenId, viewModel::selectToken)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "OSINT operations require a valid token with the osint scope. The app verifies the signature before any probe leaves the device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item {
            Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("IDENTIFIER")
                    Spacer(Modifier.height(8.dp))
                    LabTabs(
                        listOf("USERNAME", "EMAIL", "PHONE"),
                        ProfileInputType.values().indexOf(ui.inputType),
                        { viewModel.setType(ProfileInputType.values()[it]) }
                    )
                    Spacer(Modifier.height(12.dp))
                    LabInput(
                        label = when (ui.inputType) {
                            ProfileInputType.USERNAME -> "Username / handle"
                            ProfileInputType.EMAIL -> "Email address"
                            ProfileInputType.PHONE -> "Phone number (E.164 preferred)"
                        },
                        value = ui.input,
                        onValueChange = viewModel::setInput,
                        placeholder = when (ui.inputType) {
                            ProfileInputType.USERNAME -> "johndoe"
                            ProfileInputType.EMAIL -> "john.doe@example.com"
                            ProfileInputType.PHONE -> "+447700900123"
                        }
                    )
                    if (ui.inputType == ProfileInputType.EMAIL) {
                        Spacer(Modifier.height(10.dp))
                        LabInput(
                            label = "HIBP k-anonymity probe (optional password)",
                            value = ui.hibpProbe,
                            onValueChange = viewModel::setHibpProbe,
                            placeholder = "Never leaves the device — only SHA-1 prefix is sent",
                            password = true
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Only the first 5 characters of the SHA-1 hash are sent to api.pwnedpasswords.com. The suffix comparison happens on-device.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Dim
                        )
                        Spacer(Modifier.height(10.dp))
                        if (ui.hibpKeyConfigured) {
                            Text("HIBP EMAIL API KEY: CONFIGURED", style = MaterialTheme.typography.labelSmall, color = MatrixGreen)
                        } else {
                            LabInput(
                                label = "HIBP email API key (optional)",
                                value = ui.hibpApiKey,
                                onValueChange = viewModel::setHibpApiKey,
                                placeholder = "Paid HIBP API key",
                                password = true
                            )
                            Spacer(Modifier.height(6.dp))
                            DedSecButton("SAVE KEY", viewModel::saveHibpApiKey, color = DedSecYellow)
                            Spacer(Modifier.height(5.dp))
                            Text(
                                "The email breach API is separate from the free password range API and needs an HIBP key. The key is stored with AES-GCM in the Keystore.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Dim
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DedSecButton(
                            text = when {
                                ui.loading -> "SCANNING..."
                                ui.inputType == ProfileInputType.USERNAME -> "RUN 100-SITE SWEEP"
                                ui.inputType == ProfileInputType.EMAIL -> "BUILD FOOTPRINT"
                                else -> "PARSE NUMBER"
                            },
                            onClick = viewModel::run,
                            enabled = !ui.loading && ui.selectedTokenId != null,
                            filled = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (ui.loading) LoadingGlyph("LIVE")
                    }
                    if (ui.loading && ui.progressTotal > 0) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "${ui.progress}/${ui.progressTotal} · ${ui.progressLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MatrixGreen
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(4.dp).background(Hairline)) {
                            Box(
                                Modifier
                                    .fillMaxWidth(ui.progress.toFloat() / ui.progressTotal.coerceAtLeast(1))
                                    .height(4.dp)
                                    .background(DedSecYellow)
                            )
                        }
                    }
                }
            }
        }
        item { ErrorBanner(ui.error) }
        if (report != null) {
            item {
                Panel(accent = MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("PROFILE RESULT", style = MaterialTheme.typography.labelSmall, color = MatrixGreen)
                                Text(report.input, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            StatusPill("${report.elapsedMs}ms", MatrixGreen)
                        }
                        Spacer(Modifier.height(12.dp))
                        ScoreBar(report.exposureScore)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniStat("FOUND", report.found.size.toString(), MatrixGreen, Modifier.weight(1f))
                            MiniStat("MAYBE", report.maybe.size.toString(), DedSecYellow, Modifier.weight(1f))
                            MiniStat("SCANNED", report.scanned.toString(), Cyan, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Authorized target: ${report.authorizationTarget} · synced ${stamp(report.syncedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Dim
                        )
                    }
                }
            }
            item {
                LabTabs(listOf("ACCOUNTS", "CHAIN GRAPH", "FACE / EXIF"), ui.tab, viewModel::setTab)
            }
            when (ui.tab) {
                0 -> {
                    if (report.type == ProfileInputType.EMAIL) {
                        item {
                            EmailIntelCard(
                                report = report,
                                onPrepare = viewModel::prepareUsername,
                                onPivot = { viewModel.pivotToNetHack { onPivot(report.emailIntel?.domain ?: report.input) } }
                            )
                        }
                    }
                    if (report.type == ProfileInputType.PHONE) {
                        item { PhoneCard(report) }
                    }
                    if (report.type == ProfileInputType.USERNAME) {
                        item {
                            Panel(modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    SectionLabel("FOUND ACCOUNTS (${report.found.size})")
                                    Spacer(Modifier.height(6.dp))
                                    if (report.found.isEmpty()) {
                                        Text("No positive matches. This does not prove the username is unused.", style = MaterialTheme.typography.bodySmall, color = Muted)
                                    }
                                    report.found.forEach { ProbeRow(it) }
                                }
                            }
                        }
                        if (report.maybe.isNotEmpty()) {
                            item {
                                Panel(modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        SectionLabel("AMBIGUOUS RESPONSES (${report.maybe.size})", color = DedSecYellow)
                                        Spacer(Modifier.height(6.dp))
                                        report.maybe.forEach { ProbeRow(it) }
                                    }
                                }
                            }
                        }
                        item {
                            Panel(modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    SectionLabel("PIVOT ENGINE")
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Carry this identity into the network module. Try the same handle as an SSID candidate only on an authorized target.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Muted
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        DedSecButton("PIVOT → NETHACK", onClick = {
                                            viewModel.pivotToNetHack { onPivot(report.input) }
                                        }, color = MatrixGreen)
                                        DedSecButton(
                                            if (ui.exporting) "BUILDING..." else "EXPORT PDF",
                                            viewModel::exportPdf,
                                            enabled = !ui.exporting
                                        )
                                    }
                                    if (ui.exportedFile != null) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ShareFile(ui.exportedFile!!)
                                            Box(
                                                Modifier
                                                    .border(1.dp, Hairline)
                                                    .clickable {
                                                        sharePdf(context, ui.exportedFile!!)
                                                        viewModel.clearExport()
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                            ) {
                                                Text("OPEN SHARE SHEET", style = MaterialTheme.typography.labelSmall, color = Muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item {
                        Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                SectionLabel("SOCIAL GRAPH")
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Fruchterman–Reingold layout · hex nodes · dashed packet edges",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Dim
                                )
                                Spacer(Modifier.height(10.dp))
                                val graph = report.graph
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(510.dp)
                                        .background(Color(0xFF080808))
                                        .border(1.dp, Hairline)
                                ) {
                                    ForceGraph(graph.first, graph.second, Modifier.fillMaxWidth().height(510.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LegendDot("FOUND", MatrixGreen)
                                    LegendDot("MAYBE", Muted)
                                    LegendDot("HINT", Cyan)
                                    LegendDot("BREACH", DedSecRed)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Panel(modifier = Modifier.fillMaxWidth()) {
                            Column {
                                SectionLabel("FACE → USERNAME HINT")
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "This screen does not identify people. It reads EXIF and filename tokens, and counts on-device face landmarks only.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Muted
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DedSecButton("PICK IMAGE", { imagePicker.launch("image/*") }, filled = true)
                                }
                                val hints = ui.faceHints
                                if (hints != null) {
                                    Spacer(Modifier.height(12.dp))
                                    DataRow("SOURCE", hints.source)
                                    DataRow("FACES", hints.faceCount?.toString() ?: "not measured")
                                    DataRow("LANDMARKS", hints.landmarkCount?.toString() ?: "not measured")
                                    hints.exif.forEach { (key, value) -> DataRow(key, value) }
                                    Spacer(Modifier.height(10.dp))
                                    Text("CANDIDATE HANDLES", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
                                    Spacer(Modifier.height(6.dp))
                                    if (hints.usernameCandidates.isEmpty()) {
                                        Text("No filename or EXIF tokens produced a handle.", style = MaterialTheme.typography.bodySmall, color = Muted)
                                    }
                                    hints.usernameCandidates.forEach { candidate ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, Hairline)
                                                .clickable { viewModel.prepareUsername(candidate) }
                                                .padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(candidate, style = MaterialTheme.typography.bodyMedium, color = Cyan)
                                            Text("USE →", style = MaterialTheme.typography.labelSmall, color = Muted)
                                        }
                                        Spacer(Modifier.height(5.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(hints.detail, style = MaterialTheme.typography.labelSmall, color = Dim)
                                }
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
private fun ProbeRow(result: SiteProbeResult) {
    val color = when (result.state) {
        ProbeState.FOUND -> MatrixGreen
        ProbeState.MAYBE -> DedSecYellow
        ProbeState.NOT_FOUND -> Dim
        ProbeState.ERROR -> DedSecRed
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(3.dp).height(18.dp).background(color))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(result.site, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "${result.category} · HTTP ${result.httpCode ?: "—"} · ${result.latencyMs}ms",
                style = MaterialTheme.typography.labelSmall,
                color = Dim
            )
        }
        Text(result.state.name, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@Composable
private fun EmailIntelCard(report: ProfileReport, onPrepare: (String) -> Unit, onPivot: () -> Unit) {
    val email = report.emailIntel ?: return
    Panel(accent = Cyan, modifier = Modifier.fillMaxWidth()) {
        Column {
            SectionLabel("EMAIL PIVOTS", color = Cyan)
            Spacer(Modifier.height(8.dp))
            DataRow("DOMAIN", email.domain)
            DataRow("HIBP RANGE", email.breach.prefix.ifBlank { "not run" })
            DataRow(
                "HASH SUFFIX",
                if (email.breach.checked) {
                    if (email.breach.occurrences > 0) "FOUND ${email.breach.occurrences} TIMES" else "NO MATCH"
                } else "not checked",
                if (email.breach.occurrences > 0) DedSecRed else MatrixGreen
            )
            DataRow("RANGE SIZE", email.breach.totalSuffixes.toString())
            DataRow("HIBP KEY", if (email.hashibApiConfigured) "CONFIGURED" else "NOT SET")
            if (email.breaches.isNotEmpty()) {
                DataRow("BREACHES", email.breaches.joinToString(", "))
            }
            Spacer(Modifier.height(10.dp))
            Text("CANDIDATE HANDLES", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
            Spacer(Modifier.height(6.dp))
            email.usernames.forEach { handle ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Hairline)
                        .clickable { onPrepare(handle) }
                        .padding(9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(handle, style = MaterialTheme.typography.bodyMedium, color = Cyan)
                    Text("LOAD AS USERNAME", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
                Spacer(Modifier.height(4.dp))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DedSecButton("PIVOT → NETHACK", onPivot, color = MatrixGreen)
            }
            Spacer(Modifier.height(8.dp))
            Text(email.breach.detail, style = MaterialTheme.typography.labelSmall, color = Dim)
        }
    }
}

@Composable
private fun PhoneCard(report: ProfileReport) {
    val phone = report.phoneIntel ?: return
    Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
        Column {
            SectionLabel("OFFLINE PHONE INTELLIGENCE")
            Spacer(Modifier.height(8.dp))
            DataRow("E.164", phone.e164)
            DataRow("VALID", phone.valid.toString(), if (phone.valid) MatrixGreen else DedSecRed)
            DataRow("REGION", phone.region)
            DataRow("CARRIER", phone.carrier)
            DataRow("LINE TYPE", phone.lineType)
            DataRow("DETAIL", phone.detail)
            Spacer(Modifier.height(8.dp))
            Text(
                "Parsed with bundled libphonenumber metadata. No phone API was called.",
                style = MaterialTheme.typography.labelSmall,
                color = Dim
            )
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier.border(1.dp, Hairline).padding(9.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(6.dp).height(6.dp).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
    }
}
