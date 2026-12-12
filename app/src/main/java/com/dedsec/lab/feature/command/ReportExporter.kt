package com.dedsec.lab.feature.command

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.dedsec.lab.core.audit.AuditVerification
import com.dedsec.lab.core.db.AuditEntity
import com.dedsec.lab.feature.profiler.ProfileReport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportExporter @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun exportAudit(entries: List<AuditEntity>, verification: AuditVerification): File =
        withContext(Dispatchers.IO) {
            val document = PdfDocument()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(253, 240, 1)
                textSize = 20f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9f
                typeface = Typeface.MONOSPACE
            }
            val black = Paint().apply { color = Color.BLACK }
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            var canvas = page.canvas
            canvas.drawRect(0f, 0f, 595f, 842f, black)
            var y = 48f
            canvas.drawText("WD — AUDIT CHAIN", 36f, y, title)
            y += 16f
            mono.color = Color.rgb(0, 255, 65)
            canvas.drawText("AUTHORIZED LAB USE ONLY", 36f, y, mono)
            y += 14f
            mono.color = Color.WHITE
            canvas.drawText("Exported ${stamp(System.currentTimeMillis())} | ${entries.size} records", 36f, y, mono)
            y += 12f
            canvas.drawText("Chain: ${if (verification.valid) "VALID" else "BROKEN"} — ${verification.detail}", 36f, y, mono)
            y += 22f
            entries.forEachIndexed { index, entry ->
                if (y > 800f) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
                    canvas = page.canvas
                    canvas.drawRect(0f, 0f, 595f, 842f, black)
                    y = 48f
                }
                mono.color = Color.rgb(253, 240, 1)
                canvas.drawText("#${index + 1} ${entry.kind} @ ${stamp(entry.createdAt)}", 36f, y, mono)
                y += 11f
                mono.color = Color.WHITE
                for (line in wrap(entry.message, 90).take(3)) {
                    canvas.drawText(line, 44f, y, mono)
                    y += 11f
                }
                mono.color = Color.rgb(130, 130, 130)
                canvas.drawText("hash ${entry.hash.take(32)}… prev ${entry.prevHash.take(16)}…", 44f, y, mono)
                y += 16f
            }
            document.finishPage(page)
            val file = File(context.cacheDir, "dedsec_audit_${System.currentTimeMillis()}.pdf")
            file.outputStream().use { document.writeTo(it) }
            document.close()
            file
        }

    suspend fun exportProfile(report: ProfileReport): File = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        val canvas = page.canvas
        val black = Paint().apply { color = Color.BLACK }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(253, 240, 1)
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val mono = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10f
            typeface = Typeface.MONOSPACE
        }
        canvas.drawRect(0f, 0f, 595f, 842f, black)
        var y = 48f
        canvas.drawText("WD — DIGITAL FOOTPRINT", 36f, y, title)
        y += 18f
        mono.color = Color.rgb(0, 255, 65)
        canvas.drawText("AUTHORIZED LAB USE ONLY", 36f, y, mono)
        y += 24f
        mono.color = Color.WHITE
        canvas.drawText("Identifier: ${report.input}", 36f, y, mono); y += 14f
        canvas.drawText("Type: ${report.type} | Authorized target: ${report.authorizationTarget}", 36f, y, mono); y += 14f
        canvas.drawText("Exposure score: ${report.exposureScore}/100 | elapsed: ${report.elapsedMs}ms", 36f, y, mono); y += 14f
        canvas.drawText("Scanned: ${report.scanned} | found: ${report.found.size} | maybe: ${report.maybe.size}", 36f, y, mono); y += 22f
        canvas.drawText("SOCIAL GRAPH — FOUND NODES", 36f, y, title.apply { textSize = 13f }); y += 14f
        report.found.take(60).forEach { result ->
            if (y > 790f) return@forEach
            mono.color = Color.rgb(0, 255, 65)
            canvas.drawText("● ${result.site} [${result.httpCode ?: "—"}] ${result.url.take(70)}", 36f, y, mono)
            y += 12f
        }
        report.emailIntel?.let { email ->
            y += 12f
            mono.color = Color.rgb(253, 240, 1)
            canvas.drawText("EMAIL PIVOTS", 36f, y, mono); y += 12f
            mono.color = Color.WHITE
            canvas.drawText("Domain: ${email.domain}", 36f, y, mono); y += 12f
            canvas.drawText("Handles: ${email.usernames.joinToString(", ")}", 36f, y, mono); y += 12f
            canvas.drawText("HIBP range: ${email.breach.detail}", 36f, y, mono); y += 12f
            canvas.drawText("Breaches: ${email.breaches.joinToString(", ").ifBlank { "none / API key not set" }}", 36f, y, mono)
        }
        report.phoneIntel?.let { phone ->
            y += 24f
            mono.color = Color.rgb(253, 240, 1)
            canvas.drawText("PHONE", 36f, y, mono); y += 12f
            mono.color = Color.WHITE
            canvas.drawText("E.164: ${phone.e164} | valid: ${phone.valid}", 36f, y, mono); y += 12f
            canvas.drawText("Region: ${phone.region} | carrier: ${phone.carrier}", 36f, y, mono); y += 12f
            canvas.drawText("Line: ${phone.lineType} | ${phone.detail}", 36f, y, mono)
        }
        y += 24f
        mono.color = Color.rgb(130, 130, 130)
        canvas.drawText("Generated by WD. Findings are from live network responses.", 36f, y, mono)
        document.finishPage(page)
        val file = File(context.cacheDir, "dedsec_footprint_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { document.writeTo(it) }
        document.close()
        file
    }

    private fun stamp(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(time))

    private fun wrap(text: String, max: Int): List<String> {
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            if (current.length + word.length + 1 > max) {
                lines += current.toString()
                current = StringBuilder()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(word)
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
