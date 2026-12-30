package io.github.xavierro.helloclaude

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun NewsContent(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val releases = remember {
        runCatching {
            parseChangelog(context.assets.open("CHANGELOG.md").bufferedReader().use { it.readText() })
        }.getOrDefault(emptyList())
    }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Menu", fontWeight = FontWeight.Bold) }
        Text("Nouveautés", style = MaterialTheme.typography.headlineSmall, color = Navy)
    }
    if (releases.isEmpty()) Text("Notes de version indisponibles.", color = Grey)
    releases.forEach { release ->
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Title("Version ${release.version}")
                    Text(release.date, color = Grey, style = MaterialTheme.typography.bodySmall)
                }
                // versionName vaut par exemple « 0.7.0 (9) »
                if (release.version == BuildConfig.VERSION_NAME.substringBefore(' ')) Text(
                    "Version installée", style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Peach)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
            release.changes.forEach {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("•")
                    Text(it, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
