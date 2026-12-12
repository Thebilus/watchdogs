package com.dedsec.lab.feature.profiler

enum class ProfileInputType { USERNAME, EMAIL, PHONE }

enum class ProbeState { FOUND, MAYBE, NOT_FOUND, ERROR }

data class SiteProbeResult(
    val site: String,
    val category: String,
    val url: String,
    val state: ProbeState,
    val httpCode: Int?,
    val latencyMs: Long,
    val detail: String
)

data class GraphNode(
    val id: String,
    val label: String,
    val type: String,
    var x: Float = 0f,
    var y: Float = 0f
)

data class GraphEdge(val from: String, val to: String)

data class BreachHashResult(
    val checked: Boolean,
    val occurrences: Int = 0,
    val totalSuffixes: Int = 0,
    val prefix: String = "",
    val detail: String = ""
)

data class EmailIntel(
    val email: String,
    val usernames: List<String> = emptyList(),
    val domain: String = "",
    val breach: BreachHashResult = BreachHashResult(false),
    val hashibApiConfigured: Boolean = false,
    val breaches: List<String> = emptyList()
)

data class PhoneIntel(
    val raw: String,
    val e164: String = "",
    val valid: Boolean = false,
    val region: String = "",
    val carrier: String = "",
    val lineType: String = "",
    val detail: String = ""
)

data class FaceHints(
    val source: String,
    val exif: Map<String, String> = emptyMap(),
    val usernameCandidates: List<String> = emptyList(),
    val faceCount: Int? = null,
    val landmarkCount: Int? = null,
    val detail: String = ""
)

data class ProfileReport(
    val input: String,
    val type: ProfileInputType,
    val results: List<SiteProbeResult> = emptyList(),
    val emailIntel: EmailIntel? = null,
    val phoneIntel: PhoneIntel? = null,
    val faceHints: FaceHints? = null,
    val exposureScore: Int = 0,
    val elapsedMs: Long = 0,
    val scanned: Int = 0,
    val authorizationTarget: String = "",
    val syncedAt: Long = System.currentTimeMillis()
) {
    val found: List<SiteProbeResult> get() = results.filter { it.state == ProbeState.FOUND }
    val maybe: List<SiteProbeResult> get() = results.filter { it.state == ProbeState.MAYBE }
    val graph: Pair<List<GraphNode>, List<GraphEdge>>
        get() {
            val nodes = mutableListOf(GraphNode("root", input, "ROOT"))
            val edges = mutableListOf<GraphEdge>()
            val accounts = results.filter { it.state == ProbeState.FOUND || it.state == ProbeState.MAYBE }
            accounts.take(36).forEachIndexed { index, result ->
                val id = "site-$index"
                nodes += GraphNode(id, result.site, if (result.state == ProbeState.FOUND) "FOUND" else "MAYBE")
                edges += GraphEdge("root", id)
            }
            emailIntel?.usernames?.take(6)?.forEachIndexed { index, username ->
                val id = "hint-$index"
                nodes += GraphNode(id, username, "HINT")
                edges += GraphEdge("root", id)
            }
            phoneIntel?.takeIf { it.valid }?.let {
                nodes += GraphNode("phone", it.carrier.ifBlank { it.region }, "PHONE")
                edges += GraphEdge("root", "phone")
            }
            return nodes to edges
        }
}
