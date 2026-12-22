package io.github.xavierro.helloclaude

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFFD9603B))) {
                HelloScreen(onClose = { finishAndRemoveTask() })
            }
        }
    }
}

@Composable
private fun HelloScreen(onClose: () -> Unit) {
    val background = Brush.linearGradient(
        listOf(Color(0xFFFFE3C2), Color(0xFFFFC9D6), Color(0xFFCFD8FF))
    )
    Box(
        modifier = Modifier.fillMaxSize().background(background).safeDrawingPadding().padding(32.dp)
    ) {
        Card(
            modifier = Modifier.align(Alignment.Center),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 48.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Text(
                    "Hello Claude World",
                    style = MaterialTheme.typography.displayMedium,
                    color = Color(0xFF3B2F6B),
                    textAlign = TextAlign.Center
                )
                Button(onClick = onClose) {
                    Text("Fermer", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
        Text(
            "Version ${BuildConfig.VERSION_NAME}",
            modifier = Modifier.align(Alignment.BottomCenter),
            color = Color(0xFF3B2F6B)
        )
    }
}
