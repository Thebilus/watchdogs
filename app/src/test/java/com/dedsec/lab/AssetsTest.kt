package com.dedsec.lab

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class AssetsTest {
    private val assets = File("src/main/assets")

    @Test
    fun usernameCatalogHasRealTemplatesAndIsValidJson() {
        val root = JsonParser.parseString(File(assets, "wmn_data.json").readText()).asJsonObject
        val sites = root.getAsJsonArray("sites")
        assertTrue("catalog should cover 100 sites", sites.size() >= 100)
        sites.forEach { element ->
            val site = element.asJsonObject
            val url = site.get("url").asString
            assertTrue("template must use the username placeholder", url.contains("{}"))
            assertTrue("template must be https", url.startsWith("https://"))
            assertTrue(site.get("reliability").asInt in 0..100)
        }
    }

    @Test
    fun cveAndOuiAssetsParse() {
        val cves = JsonParser.parseString(File(assets, "cve.json").readText())
            .asJsonObject.getAsJsonArray("cves")
        assertTrue(cves.size() >= 20)
        assertEquals(
            3,
            File(assets, "oui.csv").readLines().first().split(',').size
        )
        assertTrue(File(assets, "default_creds.txt").readLines().count { it.contains(':') } >= 30)
    }
}
