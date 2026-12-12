package com.dedsec.lab.feature.common

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.dedsec.lab.core.db.TokenEntity
import com.dedsec.lab.core.design.DedSecRed
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.GlitchText
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.Surface
import com.dedsec.lab.core.design.VoidBlack
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ScreenHeader(
    code: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(code, style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.height(1.dp).weight(1f).background(Hairline))
        }
        Spacer(Modifier.height(8.dp))
        GlitchText(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

@Composable
fun LabInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    enabled: Boolean = true,
    password: Boolean = false,
    numeric: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .background(Surface)
                .border(1.dp, if (enabled) Hairline else Hairline.copy(alpha = 0.4f), CutCornerShape(topEnd = 6.dp))
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = Dim)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(DedSecYellow),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun TokenStrip(
    tokens: List<TokenEntity>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (tokens.isEmpty()) {
            Row(
                Modifier
                    .border(1.dp, DedSecRed.copy(alpha = 0.6f), CutCornerShape(4.dp))
                    .background(DedSecRed.copy(alpha = 0.08f))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("NO AUTHORIZATION — ISSUE A TOKEN", style = MaterialTheme.typography.labelSmall, color = DedSecRed)
            }
        }
        tokens.forEach { token ->
            val valid = !token.revoked && token.expiresAt > System.currentTimeMillis()
            val selected = token.tokenId == selectedId
            val color = when {
                !valid -> DedSecRed
                selected -> DedSecYellow
                else -> Hairline
            }
            Column(
                Modifier
                    .border(1.dp, color, CutCornerShape(topEnd = 6.dp))
                    .background(if (selected) DedSecYellow.copy(alpha = 0.07f) else Surface)
                    .clickable(enabled = valid) { onSelect(token.tokenId) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text(
                    token.target,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (valid) MaterialTheme.colorScheme.onSurface else Dim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (valid) "EXP ${stamp(token.expiresAt)}" else "EXPIRED / REVOKED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (valid) if (selected) DedSecYellow else Muted else DedSecRed
                )
            }
        }
    }
}

@Composable
fun LabTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth()) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .background(if (active) DedSecYellow else Color.Transparent)
                    .border(1.dp, if (active) DedSecYellow else Hairline)
                    .clickable { onSelect(index) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) VoidBlack else Muted,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun DataRow(
    left: String,
    right: String,
    rightColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(left, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(
            right,
            style = MaterialTheme.typography.bodySmall,
            color = rightColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.4f)
        )
    }
}

@Composable
fun ErrorBanner(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Row(
        modifier
            .fillMaxWidth()
            .background(DedSecRed.copy(alpha = 0.10f))
            .border(1.dp, DedSecRed.copy(alpha = 0.55f))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("!", style = MaterialTheme.typography.titleMedium, color = DedSecRed)
        Spacer(Modifier.width(8.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = DedSecRed)
    }
}

@Composable
fun InfoBanner(message: String?, color: Color = DedSecYellow, modifier: Modifier = Modifier) {
    if (message == null) return
    Row(
        modifier
            .fillMaxWidth()
            .background(color.copy(alpha = 0.07f))
            .border(1.dp, color.copy(alpha = 0.4f))
            .padding(10.dp)
    ) {
        Text("›", color = color, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
        Text(message, style = MaterialTheme.typography.bodySmall, color = color)
    }
}

fun stamp(time: Long): String =
    SimpleDateFormat("dd MMM HH:mm", Locale.US).format(Date(time))

@Composable
fun ShareFile(file: File, mime: String = "application/pdf") {
    val context = LocalContext.current
    Box(
        Modifier
            .border(1.dp, DedSecYellow)
            .clickable {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = mime
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Export signed report"))
            }
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text("SHARE ${file.name.take(24)}", style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
    }
}

fun sharePdf(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Export signed report"))
}
