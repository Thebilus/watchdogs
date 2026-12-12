package com.dedsec.lab.feature.command

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dedsec.lab.core.design.DedSecYellow
import com.dedsec.lab.core.design.Dim
import com.dedsec.lab.core.design.Hairline
import com.dedsec.lab.core.design.LoadingGlyph
import com.dedsec.lab.core.design.Muted
import com.dedsec.lab.core.design.Panel
import com.dedsec.lab.core.design.DedSecButton
import com.dedsec.lab.feature.common.ErrorBanner
import com.dedsec.lab.feature.common.ScreenHeader

@Composable
fun NewsScreen(viewModel: NewsViewModel = hiltViewModel()) {
    val state by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(
                "06 / EXTERNAL SIGNAL",
                "SIGNAL FEED",
                "Live RSS from The Hacker News and Krebs on Security. This is the only non-target news request."
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (state.loading) "FETCHING" else "${state.items.size} HEADLINES",
                    style = MaterialTheme.typography.labelSmall,
                    color = Muted
                )
                Spacer(Modifier.weight(1f))
                if (state.loading) LoadingGlyph("SYNC") else DedSecButton("REFRESH", viewModel::refresh)
            }
        }
        item { ErrorBanner(state.error) }
        items(state.items.size) { index ->
            val item = state.items[index]
            Panel(modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.link)))
                            }
                        }
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.source.uppercase(), style = MaterialTheme.typography.labelSmall, color = DedSecYellow)
                        Text(item.published.take(16), style = MaterialTheme.typography.labelSmall, color = Dim)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(item.title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(8.dp))
                    Text("OPEN SOURCE →", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
        }
        if (!state.loading && state.items.isEmpty() && state.error == null) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Hairline)
                        .padding(20.dp)
                ) {
                    Text("NO SIGNAL", style = MaterialTheme.typography.titleMedium, color = Muted)
                    Spacer(Modifier.height(6.dp))
                    Text("The RSS endpoints returned no items.", style = MaterialTheme.typography.bodySmall, color = Dim)
                }
            }
        }
        item {
            Column(Modifier.padding(vertical = 10.dp)) {
                Text(
                    "Headlines are parsed with XmlPullParser. No tracking SDK is present.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Dim
                )
            }
        }
    }
}
