package io.github.xavierro.helloclaude

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val PATRON = "https://lichess.org/patron"

/** Invitation à soutenir Lichess, sur l'accueil et dans Menu. */
@Composable
fun LichessTile() {
    val browser = LocalUriHandler.current
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Peach, contentColor = Navy)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Title("Lichess, libre et gratuit")
            Text("Sans publicité ni abonnement, géré par une association à but non lucratif qui vit des dons.")
            Button(
                // Sans navigateur sur l'appareil, le bouton ne fait rien plutôt que de planter
                onClick = { runCatching { browser.openUri(PATRON) } },
                colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Navy),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Soutenir Lichess ↗", fontWeight = FontWeight.Bold) }
        }
    }
}

/** En-tête d'un écran ouvert depuis Menu ; le bouton Retour d'Android y ramène aussi. */
@Composable
internal fun SubScreenHeader(title: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextButton(onClick = onBack) { Text("‹ Menu", fontWeight = FontWeight.Bold) }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Navy)
    }
}

/** Schéma : ce que l'application lit et où cela reste. */
@Composable
fun HelpContent(onBack: () -> Unit) {
    SubScreenHeader("Aide : tes données", onBack)
    SchemaBlock("lichess.org", listOf("ton compte et tes parties"), Navy, Color.White)
    Arrow()
    SchemaBlock(
        "L'application lit",
        listOf(
            "Profil : pseudo, émoji, temps, classements",
            "Historique du classement",
            "Parties : date, adversaire, résultat…",
            "Analyses : précision, phases, fautes"
        ),
        Peach, Navy
    )
    Arrow()
    SchemaBlock(
        "Ton appareil",
        listOf(
            "Chess Compagnon calcule les statistiques",
            "Il garde une copie de tes parties et un jeton",
            "Se déconnecter efface les deux"
        ),
        Color.White, Navy, BorderStroke(2.dp, Navy)
    )
    SchemaBlock(
        "Et c'est tout",
        listOf(
            "Aucun serveur Chess Compagnon",
            "Aucune publicité, aucune mesure d'audience",
            "Ton mot de passe est saisi sur lichess.org"
        ),
        Color.White, Navy, BorderStroke(2.dp, DrawGrey)
    )
}

@Composable
private fun SchemaBlock(title: String, lines: List<String>, background: Color, content: Color, border: BorderStroke? = null) {
    Card(
        Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = background, contentColor = content),
        border = border
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            lines.forEach { Text(it, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun Arrow() = Text("▼", color = Coral, fontSize = 24.sp)

private val terms = listOf(
    "L'application" to "Chess Compagnon est un projet personnel, gratuit et sans publicité, sous licence CC BY-NC 4.0 : réutilisation permise sans but lucratif, en citant ses auteurs.",
    "Lichess" to "L'application n'est pas affiliée à Lichess. Ton compte et tes parties restent soumis aux conditions d'utilisation de lichess.org.",
    "Tes données" to "Elles sont lues sur Lichess et gardées sur ton appareil. Il n'y a pas de serveur Chess Compagnon. Se déconnecter efface la copie locale et le jeton.",
    "Sans garantie" to "L'application est fournie telle quelle. Les chiffres affichés peuvent être incomplets ou contenir des erreurs.",
    "Contact" to "Une question ou un problème : github.com/XavierRo/hello-claude-world"
)

@Composable
fun TermsContent(onBack: () -> Unit) {
    SubScreenHeader("Conditions d'utilisation", onBack)
    Panel {
        terms.forEach { (title, text) ->
            Text(title, fontWeight = FontWeight.Bold)
            Text(text)
        }
    }
}
