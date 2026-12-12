package com.dedsec.lab.feature.command

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.dedsec.lab.core.db.ModuleStatusEntity
import com.dedsec.lab.core.design.Cyan
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.GlitchText
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.MatrixGreen
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.Panel
import com.dedsec.lab.core.design.PulseDot
import com.dedsec.lab.core.design.ScoreBar
import com.dedsec.lab.core.design.SectionLabel
import com.dedsec.lab.core.design.StatusPill
import com.dedsec.lab.feature.common.stamp
import com.dedsec.lab.navigation.Routes

@Composable
fun DashboardScreen(navController: NavHostController, viewModel: AppViewModel = hiltViewModel()) {
    val system by viewModel.system.collectAsStateWithLifecycle()
    val statuses by viewModel.moduleStatus.collectAsStateWithLifecycle()
    val auditCount by viewModel.auditCount.collectAsStateWithLifecycle()
    val missionCount by viewModel.missionCount.collectAsStateWithLifecycle()
    var history by remember { mutableStateOf(listOf<Float>()) }
    LaunchedEffect(system.timestamp) {
        history = (history + system.cpuPercent).takeLast(48)
    }
    val statusMap = statuses.associateBy { it.module }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulseDot(MatrixGreen)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        "CTOS NODE / LOCAL OPERATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MatrixGreen
                    )
                }
                Spacer(Modifier.height(8.dp))
                GlitchText(
                    "COMMAND CENTER",
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp, lineHeight = 38.sp),
                    color = DedSecYellow
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Real tools. Real packets. Signed permission.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(DedSecYellow)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "AUTHORIZED LAB USE ONLY",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "NO SIMULATIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Black
                    )
                }
            }
        }

        item {
            Panel(accent = MatrixGreen, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("SYSTEM MONITOR", style = MaterialTheme.typography.labelMedium, color = MatrixGreen)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "NODE ACTIVE",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        StatusPill("ONLINE", MatrixGreen)
                    }
                    Spacer(Modifier.height(10.dp))
                    Sparkline(history, MatrixGreen, Modifier.fillMaxWidth().height(54.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Metric(if (system.cpuIsProcess) "APP CPU" else "CPU", "${system.cpuPercent.toInt()}%", MatrixGreen, Modifier.weight(1f))
                        Metric("RAM", "${system.ramUsedMb}M", DedSecYellow, Modifier.weight(1f))
                        Metric("DOWN", rate(system.rxKbps), Cyan, Modifier.weight(1f))
                        Metric("UP", rate(system.txKbps), DedSecYellow, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "BAT ${system.batteryPercent}%${if (system.charging) " ⚡" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Text(
                            "STORAGE ${"%.1f".format(system.storageUsedGb)} / ${"%.1f".format(system.storageTotalGb)} GB",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                        Text(
                            "RAM ${system.ramTotalMb}M",
                            style = MaterialTheme.typography.labelSmall,
                            color = Muted
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionLabel("OPERATIONS", Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Text("$missionCount / 5 MISSIONS", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val cards = listOf(
                    ModuleCardData("01", "THE PROFILER", "OSINT chain engine", "profiler", Routes.PROFILER, DedSecYellow),
                    ModuleCardData("02", "NETHACK", "Ports · TLS · CVE", "nethack", Routes.NETHACK, MatrixGreen),
                    ModuleCardData("03", "WATCHTOWER", "ONVIF camera audit", "watchtower", Routes.WATCHTOWER, Cyan),
                    ModuleCardData("04", "PHISHGUARD", "Consent-gated Gophish", "phishguard", Routes.PHISHGUARD, DedSecYellow),
                    ModuleCardData("A0", "AUTHORIZATION", "Ed25519 target consent", "authorization", Routes.AUTHORIZATION, DedSecRed),
                    ModuleCardData("A1", "AUDIT CHAIN", "Tamper-evident log", "audit", Routes.AUDIT, MatrixGreen)
                )
                cards.chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { card ->
                            ModuleCard(
                                data = card,
                                status = statusMap[card.module],
                                modifier = Modifier.weight(1f),
                                onClick = { navController.navigate(card.route) }
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel("MISSION CONTROL")
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "REAL-SKILL CHALLENGES",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text("$missionCount/5", style = MaterialTheme.typography.titleMedium, color = DedSecYellow)
                    }
                    Spacer(Modifier.height(8.dp))
                    ScoreBar(missionCount * 20, color = DedSecYellow)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Complete a challenge by executing the real tool. No answers are stored in the app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier
                            .border(1.dp, DedSecYellow.copy(alpha = 0.4f), CutCornerShape(topEnd = 6.dp))
                            .clickable { navController.navigate(Routes.MISSIONS) }
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Text("OPEN MISSION CONTROL", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Panel(accent = MatrixGreen, modifier = Modifier.weight(1f)) {
                    Column {
                        Text("AUDIT RECORDS", style = MaterialTheme.typography.labelSmall, color = Muted)
                        Spacer(Modifier.height(6.dp))
                        Text("$auditCount", style = MaterialTheme.typography.displayMedium, color = MatrixGreen)
                        Spacer(Modifier.height(2.dp))
                        Text("SHA-256 CHAINED", style = MaterialTheme.typography.labelSmall, color = Dim)
                    }
                }
                Panel(accent = DedSecRed, modifier = Modifier.weight(1f)) {
                    Column {
                        Text("THREAT POSTURE", style = MaterialTheme.typography.labelSmall, color = Muted)
                        Spacer(Modifier.height(6.dp))
                        Text("LAB", style = MaterialTheme.typography.displayMedium, color = DedSecRed)
                        Spacer(Modifier.height(2.dp))
                        Text("AUTHORIZED SCOPE", style = MaterialTheme.typography.labelSmall, color = Dim)
                    }
                }
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(
                    "Every button calls real code. Network operations require a valid Ed25519 token.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "DEDSEC LAB · OFFLINE LOOKUPS · ZERO PYTHON",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
            }
        }
    }
}

private fun rate(kbps: Float): String =
    if (kbps >= 10f) "${kbps.toInt()}k" else "${"%.1f".format(kbps)}k"

private data class ModuleCardData(
    val code: String,
    val title: String,
    val subtitle: String,
    val module: String,
    val route: String,
    val color: Color
)

@Composable
private fun ModuleCard(
    data: ModuleCardData,
    status: ModuleStatusEntity?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .height(140.dp)
            .border(1.dp, data.color.copy(alpha = 0.35f), CutCornerShape(topEnd = 12.dp))
            .background(Color(0xFF111111))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(data.code, style = MaterialTheme.typography.labelSmall, color = data.color)
                Box(Modifier.size(6.dp).background(if (status == null) Dim else data.color))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                data.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(3.dp))
            Text(data.subtitle, style = MaterialTheme.typography.labelSmall, color = Muted)
            Spacer(Modifier.weight(1f))
            Text(
                status?.let { "${it.findings} FINDINGS" } ?: "NOT RUN",
                style = MaterialTheme.typography.labelSmall,
                color = if (status == null) Dim else data.color
            )
            if (status != null) {
                Text(
                    "@ ${stamp(status.lastRun)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
private fun Sparkline(values: List<Float>, color: Color, modifier: Modifier) {
    Canvas(modifier.background(Color(0xFF0D0D0D))) {
        if (values.size < 2) return@Canvas
        val max = 100f
        val stepX = size.width / (values.size - 1)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / max) * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = color, style = Stroke(width = 2f))
        val last = values.last()
        drawLine(
            color = color.copy(alpha = 0.15f),
            start = Offset(0f, size.height),
            end = Offset(size.width, size.height * (1f - last / 100f)),
            strokeWidth = 1f
        )
    }
}
