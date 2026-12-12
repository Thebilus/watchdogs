package com.dedsec.lab.feature.phishguard

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedsec.lab.core.db.ContactEntity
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
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.TokenStrip
import com.dedsec.lab.feature.common.stamp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun PhishGuardScreen(viewModel: PhishGuardViewModel = hiltViewModel()) {
    val tokens by viewModel.tokens.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    ui.qrPayload?.let { payload ->
        AlertDialog(
            onDismissRequest = viewModel::dismissQr,
            containerColor = Color(0xFF0A0A0A),
            title = { Text("CONSENT ATTESTATION", style = MaterialTheme.typography.headlineMedium, color = DedSecYellow) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DedSecQr(payload, 240)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "This QR contains the signed consent record. It is evidence of the operator's written-consent attestation, not a substitute for the target's signature.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Muted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissQr) { Text("CLOSE", color = DedSecYellow) }
            }
        )
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "04 / AWARENESS",
                "PHISHGUARD",
                "A Gophish control surface with a cryptographic consent ledger and zero unconsented targets."
            )
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("AUTHORIZATION")
                    Spacer(Modifier.height(8.dp))
                    TokenStrip(tokens, ui.selectedTokenId, viewModel::selectToken)
                }
            }
        }
        item {
            Panel(accent = MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SectionLabel("GOPHISH ENDPOINT", Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        StatusPill(if (ui.configured) "CONFIGURED" else "NOT CONFIGURED", if (ui.configured) MatrixGreen else DedSecRed)
                    }
                    Spacer(Modifier.height(8.dp))
                    LabInput(
                        label = "Server URL",
                        value = ui.server,
                        onValueChange = viewModel::setServer,
                        placeholder = "https://10.0.2.2:3333/"
                    )
                    Spacer(Modifier.height(8.dp))
                    LabInput(
                        label = "API key",
                        value = ui.apiKey,
                        onValueChange = viewModel::setApiKey,
                        placeholder = "Gophish API key",
                        password = true
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DedSecButton("SAVE CONFIG", viewModel::saveConfig, filled = true, color = MatrixGreen)
                        DedSecButton("SYNC CAMPAIGNS", viewModel::loadCampaigns, enabled = !ui.loading, color = DedSecYellow)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Credentials are sealed by the Android Keystore. Use a self-signed certificate exception only on an isolated lab network.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item { ErrorBanner(ui.error) }
        item { InfoBanner(ui.info, MatrixGreen) }
        if (ui.campaigns.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("CAMPAIGNS (${ui.campaigns.size})")
                    ui.campaigns.forEach { campaign ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .border(1.dp, Hairline, CutCornerShape(topEnd = 8.dp))
                                .padding(12.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(campaign.name, style = MaterialTheme.typography.titleMedium, color = DedSecYellow)
                                Text(campaign.status, style = MaterialTheme.typography.labelSmall, color = MatrixGreen)
                            }
                            DataRow("ID", campaign.id.toString())
                            DataRow("LAUNCHED", campaign.launched.take(20).ifBlank { "—" })
                            DataRow("RESULTS", campaign.results)
                        }
                    }
                }
            }
        }
        item {
            Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("CONSENT LEDGER (${contacts.size})")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Every contact needs an Ed25519 attestation signed by this installation. A campaign is refused if any selected record fails verification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(12.dp))
                    LabInput("Email", ui.contactEmail, viewModel::setContactEmail, placeholder = "person@lab.local")
                    Spacer(Modifier.height(8.dp))
                    LabInput("Display name", ui.contactName, viewModel::setContactName, placeholder = "Lab volunteer")
                    Spacer(Modifier.height(8.dp))
                    LabInput("Consent reference / note", ui.contactNote, viewModel::setContactNote, placeholder = "Signed form dated 2026-01-01")
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (ui.contactConsent) DedSecYellow.copy(alpha = 0.5f) else Hairline)
                            .clickable { viewModel.setContactConsent(!ui.contactConsent) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ui.contactConsent,
                            onCheckedChange = viewModel::setContactConsent,
                            colors = CheckboxDefaults.colors(checkedColor = DedSecYellow, checkmarkColor = Color.Black, uncheckedColor = Muted)
                        )
                        Text(
                            "I hold written consent from this person for awareness training.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    DedSecButton("SIGN CONSENT RECORD", viewModel::addContact, enabled = !ui.loading, filled = true)
                    if (ui.loading) {
                        Spacer(Modifier.height(8.dp))
                        LoadingGlyph("WORKING")
                    }
                    Spacer(Modifier.height(12.dp))
                    contacts.forEach { contact ->
                        ContactRow(
                            contact = contact,
                            selected = contact.email in ui.selectedContacts,
                            onToggle = { viewModel.toggleContact(contact.email) },
                            onQr = { viewModel.showQr(contact.email) },
                            onDelete = { viewModel.removeContact(contact.email) }
                        )
                    }
                }
            }
        }
        item {
            Panel(accent = DedSecRed, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("LAUNCH A CONSENTED CAMPAIGN")
                    Spacer(Modifier.height(8.dp))
                    LabInput("Campaign name", ui.campaignName, viewModel::setCampaignName, placeholder = "Q1 awareness test")
                    Spacer(Modifier.height(8.dp))
                    LabInput("Gophish template name", ui.templateName, viewModel::setTemplate)
                    Spacer(Modifier.height(8.dp))
                    LabInput("Landing page name", ui.pageName, viewModel::setPage)
                    Spacer(Modifier.height(8.dp))
                    LabInput("Sending profile name", ui.smtpName, viewModel::setSmtp)
                    Spacer(Modifier.height(8.dp))
                    LabInput("Training URL", ui.targetUrl, viewModel::setTargetUrl)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${ui.selectedContacts.size} consented contacts selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ui.selectedContacts.isEmpty()) DedSecRed else MatrixGreen
                    )
                    Spacer(Modifier.height(8.dp))
                    DedSecButton(
                        if (ui.loading) "CHECKING..." else "VERIFY CONSENT + CREATE CAMPAIGN",
                        viewModel::createCampaign,
                        enabled = !ui.loading,
                        filled = true,
                        color = DedSecRed
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Gophish must already contain the named template, page and sending profile. The app does not ship email templates or SMTP credentials.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ContactRow(
    contact: ContactEntity,
    selected: Boolean,
    onToggle: () -> Unit,
    onQr: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(1.dp, if (selected) MatrixGreen.copy(alpha = 0.6f) else Hairline)
            .clickable(onClick = onToggle)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(if (selected) MatrixGreen else Dim))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(contact.displayName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(contact.email, style = MaterialTheme.typography.labelSmall, color = Muted)
            Text("SIGNED ${stamp(contact.consentedAt)}", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
        }
        Text("QR", style = MaterialTheme.typography.labelSmall, color = DedSecYellow, modifier = Modifier.clickable(onClick = onQr).padding(6.dp))
        Text("×", style = MaterialTheme.typography.titleMedium, color = DedSecRed, modifier = Modifier.clickable(onClick = onDelete).padding(6.dp))
    }
}

@Composable
private fun DedSecQr(payload: String, size: Int) {
    val bitmap = remember(payload, size) {
        val matrix = QRCodeWriter().encode(
            payload,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.MARGIN to 1, EncodeHintType.CHARACTER_SET to "UTF-8")
        )
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until size) {
                for (y in 0 until size) {
                    setPixel(x, y, if (matrix[x, y]) android.graphics.Color.rgb(253, 240, 1) else android.graphics.Color.BLACK)
                }
            }
        }
    }
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "Consent QR",
        modifier = Modifier.size(240.dp).border(1.dp, DedSecYellow).padding(8.dp)
    )
}
