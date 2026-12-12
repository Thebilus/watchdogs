package com.dedsec.lab.feature.consent

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dedsec.lab.R
import com.dedsec.lab.core.design.DedSecButton
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.GlitchText
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.HexGridBackground
import com.dedsec.lab.core.design.MatrixRain
import com.dedsec.lab.core.design.MatrixGreen
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.ScanlineOverlay
import com.dedsec.lab.core.design.Surface
import com.dedsec.lab.core.design.VoidBlack

@Composable
fun ConsentScreen(onAccept: (String) -> Unit) {
    var jurisdiction by remember { mutableStateOf("") }
    var accepted by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(VoidBlack)) {
        MatrixRain(Modifier.fillMaxSize(), alpha = 0.18f)
        HexGridBackground(Modifier.fillMaxSize(), alpha = 0.045f)
        ScanlineOverlay(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(DedSecRed))
                Spacer(Modifier.width(8.dp))
                Text(
                    "AUTHORIZED LAB USE ONLY",
                    style = MaterialTheme.typography.labelMedium,
                    color = DedSecRed
                )
            }
            Spacer(Modifier.height(32.dp))
            Image(
                painter = painterResource(R.drawable.wd_logo),
                contentDescription = "WD logo",
                modifier = Modifier.size(96.dp)
            )
            Spacer(Modifier.height(8.dp))
            GlitchText(
                text = "WD",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp),
                color = DedSecYellow
            )
            Text(
                "LAB // MOBILE OPS",
                style = MaterialTheme.typography.labelLarge,
                color = Muted
            )
            Spacer(Modifier.height(30.dp))
            Text(
                "RULES OF ENGAGEMENT",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "This tool performs real network requests, real TLS handshakes and real camera commands. It is not a simulation.",
                style = MaterialTheme.typography.bodyMedium,
                color = Muted
            )
            Spacer(Modifier.height(22.dp))
            ConsentRule("01", "SCOPE", "Scan only devices that you own, or devices for which the owner gave you written permission. Every scan checks an Ed25519 authorization token first.")
            ConsentRule("02", "LAW", "Computer misuse law depends on your jurisdiction. You are responsible for the legal basis of every action.")
            ConsentRule("03", "EVIDENCE", "Every authorization, scan and pivot is written to an append-only audit chain. Each record is signed and linked to the previous record.")
            ConsentRule("04", "PRIVACY", "Do not use the Profiler to identify people. Face analysis is limited to landmarks and EXIF metadata. It does not perform face recognition.")
            ConsentRule("05", "RESTRAINT", "WatchTower never exploits a camera. Credential tests stop after three attempts. The only remote state change is a standard privacy mask.")
            Spacer(Modifier.height(24.dp))
            Text("JURISDICTION OF USE", style = MaterialTheme.typography.labelMedium, color = DedSecYellow)
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Surface)
                    .border(1.dp, if (jurisdiction.isBlank()) Hairline else DedSecYellow.copy(alpha = 0.5f))
                    .padding(14.dp)
            ) {
                if (jurisdiction.isEmpty()) {
                    Text("e.g. England and Wales / California, USA", color = Dim, style = MaterialTheme.typography.bodyMedium)
                }
                BasicTextField(
                    value = jurisdiction,
                    onValueChange = { jurisdiction = it.take(80) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(DedSecYellow),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, if (accepted) DedSecYellow.copy(alpha = 0.6f) else Hairline, CutCornerShape(topEnd = 8.dp))
                    .clickable { accepted = !accepted }
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = { accepted = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = DedSecYellow,
                        uncheckedColor = Muted,
                        checkmarkColor = VoidBlack
                    )
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "I confirm that I have read these rules. I will use WD only on authorized targets, and I accept the legal responsibility for my actions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (accepted) MaterialTheme.colorScheme.onSurface else Muted
                )
            }
            Spacer(Modifier.height(18.dp))
            DedSecButton(
                text = "I ACCEPT — ENTER LAB",
                onClick = { onAccept(jurisdiction.trim()) },
                enabled = accepted && jurisdiction.isNotBlank(),
                filled = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ED25519 / AES-GCM", style = MaterialTheme.typography.labelSmall, color = Dim)
                Text("NO PYTHON RUNTIME", style = MaterialTheme.typography.labelSmall, color = Dim)
                Text("v1.0.0", style = MaterialTheme.typography.labelSmall, color = Dim)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Consent is encrypted with an Android Keystore key and stored on this device only.",
                style = MaterialTheme.typography.labelSmall,
                color = Dim
            )
        }
    }
}

@Composable
private fun ConsentRule(number: String, title: String, body: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp)) {
        Text(number, style = MaterialTheme.typography.labelMedium, color = DedSecYellow, modifier = Modifier.width(32.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Hairline))
}
