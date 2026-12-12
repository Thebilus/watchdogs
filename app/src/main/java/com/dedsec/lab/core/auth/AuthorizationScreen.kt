package com.dedsec.lab.core.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.dedsec.lab.core.db.TargetEntity
import com.dedsec.lab.core.db.TokenEntity
import com.dedsec.lab.feature.common.DataRow
import com.dedsec.lab.feature.common.ErrorBanner
import com.dedsec.lab.feature.common.InfoBanner
import com.dedsec.lab.feature.common.LabInput
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.feature.common.stamp

@Composable
fun AuthorizationScreen(viewModel: AuthViewModel = hiltViewModel()) {
    val targets by viewModel.targets.collectAsStateWithLifecycle()
    val tokens by viewModel.tokens.collectAsStateWithLifecycle()
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "A0 / CRYPTOGRAPHIC GATE",
                "AUTHORIZATION",
                "No signature. No scan. The target public key must verify the Ed25519 token before any module runs."
            )
        }
        item {
            Panel(accent = DedSecRed, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text("AUTHORIZED LAB USE ONLY", style = MaterialTheme.typography.labelMedium, color = DedSecRed, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Create a demo target keypair only for a device or identity you control. The private key is encrypted by an AES-256-GCM Android Keystore key. On supported hardware, the key requests StrongBox.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }
        }
        item { ErrorBanner(ui.error) }
        item { InfoBanner(ui.info) }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("NEW DEMO TARGET")
                    Spacer(Modifier.height(10.dp))
                    LabInput(
                        label = "Target IP / domain / identity",
                        value = ui.targetInput,
                        onValueChange = viewModel::setTarget,
                        placeholder = "192.168.1.10 or lab.local"
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("SCOPE", style = MaterialTheme.typography.labelSmall, color = Muted)
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Scope.all.forEach { scope ->
                            val active = scope in ui.selectedScopes
                            Column(
                                Modifier
                                    .weight(1f)
                                    .background(if (active) DedSecYellow.copy(alpha = 0.14f) else Color.Transparent)
                                    .border(1.dp, if (active) DedSecYellow else Hairline)
                                    .clickable { viewModel.toggleScope(scope) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    scope.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) DedSecYellow else Muted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    DedSecButton(
                        text = if (ui.busy) "GENERATING..." else "GENERATE KEYS + SIGN TOKEN",
                        onClick = viewModel::createTarget,
                        enabled = !ui.busy,
                        filled = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "This is the demo trust model: the app creates the target keypair and signs the token. In a real engagement, the target owner signs on their own device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Dim
                    )
                }
            }
        }
        item { SectionLabel("AUTHORIZED TARGETS (${targets.size})") }
        if (targets.isEmpty()) {
            item {
                Text(
                    "No targets yet. Create one above, then issue an authorization token.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
        }
        items(targets.size) { index ->
            TargetCard(
                target = targets[index],
                onIssue = { viewModel.issue(targets[index].targetId) },
                onDelete = { viewModel.deleteTarget(targets[index]) },
                busy = ui.busy
            )
        }
        item { SectionLabel("TOKENS (${tokens.size})") }
        items(tokens.size) { index ->
            val token = tokens[index]
            TokenCard(
                token = token,
                onVerify = { viewModel.verifyToken(token) },
                onRevoke = { viewModel.revoke(token) }
            )
        }
        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("WHAT IS VERIFIED")
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "1. The token exists in the append-only authorization store.\n" +
                            "2. The target's Ed25519 public key verifies the canonical payload.\n" +
                            "3. The requested scope is present.\n" +
                            "4. The token has not expired or been revoked.\n" +
                            "5. The scanned host matches the authorized target.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "A failed check writes a red event to the audit chain and aborts the operation.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DedSecRed
                    )
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun TargetCard(
    target: TargetEntity,
    onIssue: () -> Unit,
    onDelete: () -> Unit,
    busy: Boolean
) {
    Panel(accent = Hairline, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(target.target, style = MaterialTheme.typography.titleLarge, color = DedSecYellow)
                Text("${target.scope.split(",").size} SCOPES", style = MaterialTheme.typography.labelSmall, color = Muted)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                target.scope.split(",").joinToString(" · ") { Scope.label(it) },
                style = MaterialTheme.typography.labelSmall,
                color = Muted
            )
            Spacer(Modifier.height(8.dp))
            DataRow("PUBLIC KEY", target.publicKey.take(30) + "…")
            DataRow("CREATED", stamp(target.createdAt))
            DataRow("DEMO", if (target.demo) "YES · APP-SIGNED" else "NO")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DedSecButton(
                    if (busy) "SIGNING..." else "ISSUE TOKEN",
                    onClick = onIssue,
                    enabled = !busy,
                    filled = true
                )
                DedSecButton("DELETE", onClick = onDelete, color = DedSecRed)
            }
        }
    }
}

@Composable
private fun TokenCard(token: TokenEntity, onVerify: () -> Unit, onRevoke: () -> Unit) {
    val valid = !token.revoked && token.expiresAt > System.currentTimeMillis()
    val accent = when {
        token.revoked -> DedSecRed
        !valid -> DedSecRed
        else -> MatrixGreen
    }
    Panel(accent = accent, modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(token.target, style = MaterialTheme.typography.titleMedium, color = accent)
                Text(
                    when {
                        token.revoked -> "REVOKED"
                        !valid -> "EXPIRED"
                        else -> "ACTIVE"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent
                )
            }
            Spacer(Modifier.height(6.dp))
            DataRow("TOKEN ID", token.tokenId.take(18) + "…")
            DataRow("SCOPE", token.scope.split(",").joinToString(" · "))
            DataRow("EXPIRES", stamp(token.expiresAt), accent)
            DataRow("SIGNATURE", token.signature.take(34) + "…")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DedSecButton("VERIFY ED25519", onVerify, enabled = valid, color = MatrixGreen)
                if (!token.revoked) DedSecButton("REVOKE", onRevoke, color = DedSecRed)
            }
        }
    }
}
