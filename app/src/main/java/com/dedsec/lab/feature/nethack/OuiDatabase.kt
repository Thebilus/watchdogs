package com.dedsec.lab.feature.nethack

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OuiDatabase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @Volatile
    private var vendors: Map<String, String>? = null

    fun lookup(macInput: String): MacVendor {
        val normalized = macInput
            .uppercase()
            .replace('-', ':')
            .replace(".", "")
            .let { raw ->
                if (raw.length == 12 && !raw.contains(':')) {
                    raw.chunked(2).joinToString(":")
                } else raw
            }
        val prefix = normalized.take(8)
        val vendor = load()[prefix]
        return MacVendor(normalized, vendor ?: "UNKNOWN VENDOR", vendor != null)
    }

    fun count(): Int = load().size

    private fun load(): Map<String, String> {
        vendors?.let { return it }
        val map = context.assets.open("oui.csv").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }
                .mapNotNull { line ->
                    val parts = line.split(',', limit = 2)
                    if (parts.size == 2) parts[0].uppercase() to parts[1].trim() else null
                }
                .toMap()
        }
        vendors = map
        return map
    }
}
