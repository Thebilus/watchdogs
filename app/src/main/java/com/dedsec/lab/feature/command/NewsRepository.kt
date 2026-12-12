package com.dedsec.lab.feature.command

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import javax.inject.Inject
import javax.inject.Singleton

data class NewsItem(
    val title: String,
    val link: String,
    val source: String,
    val published: String
)

@Singleton
class NewsRepository @Inject constructor(
    private val client: OkHttpClient
) {
    private val feeds = listOf(
        "The Hacker News" to "https://feeds.feedburner.com/TheHackersNews",
        "Krebs on Security" to "https://krebsonsecurity.com/feed/"
    )

    suspend fun fetch(limit: Int = 12): List<NewsItem> = withContext(Dispatchers.IO) {
        val items = mutableListOf<NewsItem>()
        feeds.forEach { (source, url) ->
            runCatching {
                val request = Request.Builder().url(url).header("User-Agent", "DedSecLab/1.0").get().build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        items += parse(response.body?.string().orEmpty(), source)
                    }
                }
            }
        }
        items.sortedByDescending { it.published }.take(limit)
    }

    private fun parse(xml: String, source: String): List<NewsItem> {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))
        val items = mutableListOf<NewsItem>()
        var title = ""
        var link = ""
        var date = ""
        var inItem = false
        var currentTag = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name
                    if (currentTag == "item" || currentTag == "entry") {
                        inItem = true
                        title = ""
                        link = ""
                        date = ""
                    } else if (inItem && currentTag == "link") {
                        link = parser.getAttributeValue(null, "href") ?: parser.nextText()
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inItem) {
                        when (currentTag) {
                            "title" -> title += parser.text
                            "pubDate", "published", "updated" -> date += parser.text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" || parser.name == "entry") {
                        inItem = false
                        if (title.isNotBlank() && link.isNotBlank()) {
                            items += NewsItem(title.trim(), link.trim(), source, date.trim())
                        }
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }
        return items
    }
}
