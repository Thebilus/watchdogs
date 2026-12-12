package com.dedsec.lab.feature.command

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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.MatrixGreen
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.Panel
import com.dedsec.lab.core.design.SectionLabel
import com.dedsec.lab.core.design.DedSecButton
import com.dedsec.lab.feature.common.ScreenHeader
import com.dedsec.lab.navigation.Routes

private data class Mission(
    val id: String,
    val number: String,
    val title: String,
    val concept: String,
    val exercise: String,
    val route: String,
    val action: String
)

private val missions = listOf(
    Mission(
        "ed25519", "M-01", "THE SIGNATURE",
        "Ed25519 authorization",
        "Open Authorization and verify a signed token. The operation only counts when the signature verifies against the stored target public key.",
        Routes.AUTHORIZATION, "OPEN AUTH"
    ),
    Mission(
        "hibp", "M-02", "THE RANGE",
        "HIBP k-anonymity",
        "Run an email profile with a password probe. Only the first five SHA-1 characters leave the device; the suffix is matched locally.",
        Routes.PROFILER, "OPEN PROFILER"
    ),
    Mission(
        "sni", "M-03", "THE SNI",
        "TLS ClientHello",
        "Run a TLS inspection against an authorized host. Read the SNI value that the app actually sent in the handshake.",
        Routes.NETHACK, "OPEN NETHACK"
    ),
    Mission(
        "oui", "M-04", "THE VENDOR",
        "Offline OUI lookup",
        "Resolve a known MAC prefix against the bundled IEEE OUI table. No network request is made for this lookup.",
        Routes.NETHACK, "OPEN OUI"
    ),
    Mission(
        "onvif", "M-05", "THE EXPOSURE",
        "ONVIF anonymous auth",
        "Probe a discovered camera with GetSystemDateAndTime. The result shows whether the camera answers before authentication.",
        Routes.WATCHTOWER, "OPEN WATCHTOWER"
    )
)

@Composable
fun MissionScreen(navController: NavHostController, viewModel: MissionViewModel = hiltViewModel()) {
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                "05 / TRAINING",
                "MISSION CONTROL",
                "Five challenges. Each one is verified by running the real module, not by a quiz."
            )
        }
        item {
            Panel(accent = DedSecYellow, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CAMPAIGN PROGRESS", style = MaterialTheme.typography.labelMedium, color = DedSecYellow)
                        Text("${completed.size} / 5", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        missions.forEach { mission ->
                            val done = mission.id in completed
                            Column(Modifier.weight(1f)) {
                                Text(
                                    mission.number,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (done) DedSecYellow else Dim
                                )
                                Spacer(Modifier.height(4.dp))
                                androidx.compose.foundation.layout.Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .background(if (done) DedSecYellow else Hairline)
                                )
                            }
                        }
                    }
                }
            }
        }
        items(missions.size) { index ->
            val mission = missions[index]
            val done = mission.id in completed
            Panel(
                accent = if (done) MatrixGreen else Hairline,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(mission.number, style = MaterialTheme.typography.labelMedium, color = DedSecYellow)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                if (done) "VERIFIED" else "UNVERIFIED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) MatrixGreen else Muted
                            )
                        }
                        if (done) Text("✓", color = MatrixGreen, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        mission.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(mission.concept, style = MaterialTheme.typography.labelMedium, color = Muted)
                    Spacer(Modifier.height(10.dp))
                    Text(mission.exercise, style = MaterialTheme.typography.bodySmall, color = Muted)
                    Spacer(Modifier.height(12.dp))
                    DedSecButton(
                        text = if (done) "REVISIT MODULE" else mission.action,
                        onClick = { navController.navigate(mission.route) },
                        color = if (done) MatrixGreen else DedSecYellow
                    )
                }
            }
        }
        item {
            Column {
                Text(
                    "Completing a mission writes a real event to the signed audit chain.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
                Spacer(Modifier.height(12.dp))
                androidx.compose.foundation.layout.Row {
                    DedSecButton(
                        text = "RESET PROGRESS",
                        onClick = viewModel::reset,
                        color = DedSecRed,
                        filled = false
                    )
                }
            }
        }
    }
}
