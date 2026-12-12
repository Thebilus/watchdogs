package com.dedsec.lab.feature.profiler

import android.content.Context
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class SiteTemplate(
    val name: String,
    val template: String,
    val category: String,
    val reliability: Int,
    val notFoundCodes: Set<Int>,
    val maybeCodes: Set<Int>,
    val marker: String?
)

@Singleton
class SiteCatalog @Inject constructor(
    @ApplicationContext private val context: Context
) {
    @Volatile
    private var cached: List<SiteTemplate>? = null

    fun sites(): List<SiteTemplate> {
        cached?.let { return it }
        val json = context.assets.open("wmn_data.json").bufferedReader().use { it.readText() }
        val root = JsonParser.parseString(json).asJsonObject
        val list = root.getAsJsonArray("sites").map { element ->
            val obj = element.asJsonObject
            SiteTemplate(
                name = obj.get("name").asString,
                template = obj.get("url").asString,
                category = obj.get("category").asString,
                reliability = obj.get("reliability").asInt,
                notFoundCodes = obj.getAsJsonArray("notFound").map { it.asInt }.toSet(),
                maybeCodes = obj.getAsJsonArray("maybe").map { it.asInt }.toSet(),
                marker = obj.get("marker")?.takeUnless { it.isJsonNull }?.asString
            )
        }.sortedByDescending { it.reliability }.take(100)
        cached = list
        return list
    }
}
