package com.dedsec.lab.core.audit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedsec.lab.core.db.AuditEntity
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
import com.dedsec.lab.feature.common.ErrorBanner
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.ShareFile
import com.dedsec.lab.feature.common.stamp

@Composable
fun AuditScreen(viewModel: AuditViewModel = hiltViewModel()) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "A1 / EVIDENCE",
                "AUDIT CHAIN",
                "Append-only Room records. Each row commits prev_hash, payload and an Ed25519 signature with SHA-256."
            )
        }
        item {
            Panel(
                accent = when {
                    ui.verification == null -> Hairline
                    ui.verification?.valid == true -> MatrixGreen
                    else -> DedSecRed
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SectionLabel("CHAIN INTEGRITY", Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            if (ui.verification == null) "NOT VERIFIED" else if (ui.verification!!.valid) "INTACT" else "BROKEN",
                            if (ui.verification?.valid == true) MatrixGreen else if (ui.verification == null) Muted else DedSecRed
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("${entries.size} RECORDS · GENESIS ${AuditRepository.GENESIS.take(16)}…", style = MaterialTheme.typography.labelSmall, color = Muted)
                    Spacer(Modifier.height(8.dp))
                    if (ui.verification != null) {
                        Text(ui.verification!!.detail, style = MaterialTheme.typography.bodySmall, color = if (ui.verification!!.valid) MatrixGreen else DedSecRed)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DedSecButton(
                            if (ui.verifying) "CHECKING..." else "VERIFY CHAIN",
                            viewModel::verify,
                            enabled = !ui.verifying,
                            color = MatrixGreen,
                            filled = true
                        )
                        DedSecButton(
                            if (ui.exporting) "BUILDING PDF..." else "EXPORT SIGNED PDF",
                            viewModel::export,
                            enabled = !ui.exporting
                        )
                    }
                    if (ui.verifying || ui.exporting) {
                        Spacer(Modifier.height(8.dp))
                        LoadingGlyph("PROCESSING")
                    }
                    ui.exportedFile?.let { file ->
                        Spacer(Modifier.height(10.dp))
                        ShareFile(file)
                    }
                }
            }
        }
        item { ErrorBanner(ui.error) }
        if (entries.isEmpty()) {
            item {
                Panel(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text("CHAIN EMPTY", style = MaterialTheme.typography.titleMedium, color = Muted)
                        Spacer(Modifier.height(5.dp))
                        Text(
                            "Create a target keypair or run a scan. The first record will link to the genesis hash.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Dim
                        )
                    }
                }
            }
        } else {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SectionLabel("APPEND-ONLY LOG", Modifier.weight(1f))
                    Text("NEWEST FIRST", style = MaterialTheme.typography.labelSmall, color = Dim)
                }
            }
            items(entries.size) { index ->
                AuditRow(entries[entries.size - 1 - index], entries.size - index)
            }
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("HOW TO TAMPER-CHECK")
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "The verifier walks rows in sequence. It recomputes each hash from prev_hash + message + payload + signature + timestamp, compares it with the stored hash, then verifies the Ed25519 signature over the canonical payload. A single modified byte breaks the chain.",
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
private fun AuditRow(entry: AuditEntity, displayIndex: Int) {
    val color = when {
        entry.kind.contains("FAIL") || entry.kind.contains("REJECT") -> DedSecRed
        entry.kind.contains("PIVOT") -> DedSecYellow
        entry.kind.contains("AUTH") -> DedSecYellow
        else -> MatrixGreen
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(Color(0xFF0C0C0C))
            .border(1.dp, Hairline)
            .padding(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#$displayIndex", style = MaterialTheme.typography.labelSmall, color = Dim)
                Spacer(Modifier.width(7.dp))
                Text(entry.kind, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
            }
            Text(stamp(entry.createdAt), style = MaterialTheme.typography.labelSmall, color = Dim)
        }
        Spacer(Modifier.height(5.dp))
        Text(entry.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        if (entry.payload.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(entry.payload.take(180), style = MaterialTheme.typography.labelSmall, color = Muted)
        }
        Spacer(Modifier.height(5.dp))
        Text("HASH ${entry.hash.take(44)}…", style = MaterialTheme.typography.labelSmall, color = Dim)
        Text("PREV ${entry.prevHash.take(44)}…", style = MaterialTheme.typography.labelSmall, color = Dim)
        Text("SIG  ${entry.signature.take(40)}…", style = MaterialTheme.typography.labelSmall, color = color.copy(alpha = 0.75f))
    }
}
