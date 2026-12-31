package io.github.xavierro.helloclaude

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Navy = Color(0xFF062352)
val Background = Color(0xFFF7F7F5)
internal val Coral = Color(0xFFFD7251)
internal val Peach = Color(0xFFFECCA7)
internal val Grey = Color(0xFF5F6673)
internal val Green = Color(0xFF2E7D32)
internal val Red = Color(0xFFC62828)
internal val DrawGrey = Color(0xFFB5B8BD)

private data class Tab(val label: String, val icon: Int)

private val tabs = listOf(
    Tab("Accueil", R.drawable.ic_home),
    Tab("Parties", R.drawable.ic_analyse),
    Tab("Progression", R.drawable.ic_progres),
    Tab("Tournoi", R.drawable.ic_tournoi),
    Tab("Menu", R.drawable.ic_menu)
)

@Composable
fun App(
    screen: Screen,
    games: GamesState,
    onSync: (Boolean) -> Unit,
    onOpenGame: (Game) -> Unit,
    onLogin: () -> Unit,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Conservés quand on change d'onglet
    val filters = rememberGamesFilters()
    val list = rememberLazyListState()
    val progress = rememberProgressFilters()
    // Écran ouvert depuis Menu : "", "news", "help" ou "terms"
    var page by rememberSaveable { mutableStateOf("") }
    val home = (screen as? Screen.Ready)?.home
    Scaffold(
        containerColor = Background,
        topBar = { Header(home) },
        bottomBar = {
            if (home != null) NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = {
                            tab = index
                            page = ""
                        },
                        icon = {
                            // Les pictogrammes dessinés gardent leurs couleurs (blanc compris)
                            val drawn = item.icon in listOf(R.drawable.ic_home, R.drawable.ic_analyse, R.drawable.ic_progres)
                            Icon(
                                painterResource(item.icon), contentDescription = null,
                                tint = if (drawn) Color.Unspecified else Navy,
                                modifier = Modifier.size(32.dp)
                            )
                        },
                        label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Peach,
                            selectedIconColor = Navy, unselectedIconColor = Navy,
                            selectedTextColor = Navy, unselectedTextColor = Navy
                        )
                    )
                }
            }
        }
    ) { padding ->
        // Cet écran gère lui-même son défilement
        if (home != null && tab == 1) GamesContent(games, filters, list, onSync, onOpenGame, Modifier.padding(padding))
        else Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 900.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (screen) {
                    is Screen.Login -> Login(screen.message, onLogin)
                    Screen.Loading -> CircularProgressIndicator()
                    is Screen.Failed -> {
                        Text(screen.message, color = Navy, textAlign = TextAlign.Center)
                        MainButton("Réessayer", onRetry)
                        TextButton(onClick = onLogout) { Text("Se déconnecter") }
                    }
                    is Screen.Ready -> when (tab) {
                        0 -> HomeContent(screen.home, onRetry, { tab = 1 }, { tab = 2 })
                        2 -> ProgressContent(games, progress, onSync)
                        4 -> when (page) {
                            "news" -> NewsContent { page = "" }
                            "help" -> HelpContent { page = "" }
                            "terms" -> TermsContent { page = "" }
                            else -> Menu({ page = it }, onLogout, onClose)
                        }
                        else -> Panel {
                            Title(tabs[tab].label)
                            Text("Bientôt disponible : la maquette reste à valider.", color = Grey)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Logo(size: Int) {
    Box(Modifier.size(size.dp).clip(RoundedCornerShape((size / 4).dp)).background(Peach)) {
        Image(
            painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(1.45f)
        )
    }
}

@Composable
private fun Header(home: Home?) {
    Surface(color = Navy, contentColor = Color.White) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Logo(44)
            Text(
                "Chess Compagnon", style = MaterialTheme.typography.titleLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            if (home != null) {
                Text(home.username, color = Peach, maxLines = 1)
                Flair(home, 26)
            }
        }
    }
}

@Composable
private fun Flair(home: Home, size: Int) {
    home.flair?.let {
        Image(it.asImageBitmap(), contentDescription = "Émoji Lichess", modifier = Modifier.size(size.dp))
    }
}

@Composable
private fun Login(message: String?, onLogin: () -> Unit) {
    Spacer(Modifier.height(16.dp))
    Logo(200)
    Text(
        "Comprendre ses parties, progresser", style = MaterialTheme.typography.headlineMedium,
        color = Navy, textAlign = TextAlign.Center
    )
    Text("Connecte ton compte pour retrouver tes parties.", color = Grey, textAlign = TextAlign.Center)
    MainButton("Se connecter avec Lichess", onLogin)
    Text("Ton mot de passe reste sur lichess.org.", color = Grey, style = MaterialTheme.typography.bodySmall)
    message?.let { Text(it, color = Red, textAlign = TextAlign.Center) }
}

@Composable
private fun MainButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = Navy),
        shape = RoundedCornerShape(14.dp)
    ) { Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp)) }
}

@Composable
internal fun Panel(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val modifier = Modifier.fillMaxWidth()
    val colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = Navy)
    val inner: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
    if (onClick == null) Card(modifier = modifier, colors = colors, content = inner)
    else Card(onClick = onClick, modifier = modifier, colors = colors, content = inner)
}

@Composable
internal fun Title(text: String) = Text(text, style = MaterialTheme.typography.titleLarge)

@Composable
private fun Stat(label: String, value: String, note: String? = null) {
    Column {
        Text(label, color = Grey, style = MaterialTheme.typography.bodyMedium)
        Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        note?.let { Text(it, color = Grey, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun Picto(icon: Int, description: String) {
    Box(
        Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Peach),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painterResource(icon), contentDescription = description,
            tint = Color.Unspecified, modifier = Modifier.size(44.dp)
        )
    }
}

private fun Rating.text() = if (provisional) "$value ?" else "$value"

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeContent(home: Home, onRefresh: () -> Unit, onGames: () -> Unit, onProgress: () -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Flair(home, 56)
            Column {
                Text("Bonjour ${home.username}", style = MaterialTheme.typography.headlineSmall)
                val days = home.playSeconds / 86_400
                val hours = home.playSeconds % 86_400 / 3_600
                Text("$days jours et $hours heures passés à jouer", color = Grey)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            home.blitz?.let { Stat("Blitz", it.text()) }
            home.rapid?.let { Stat("Rapide", it.text()) }
        }
    }

    Panel(onClick = onGames) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Stat("Nombre total de parties", "%,d".format(home.all)) }
            Picto(R.drawable.ic_analyse, "Voir mes parties")
        }
        ResultBar(home.wins, home.draws, home.losses)
        val total = (home.wins + home.draws + home.losses).coerceAtLeast(1)
        fun percent(n: Int) = "${Math.round(n * 100f / total)} %"
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Stat("Victoires", "${home.wins}", percent(home.wins))
            Stat("Nulles", "${home.draws}", percent(home.draws))
            Stat("Défaites", "${home.losses}", percent(home.losses))
        }
    }

    Panel(onClick = onProgress) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Title("Cette semaine") }
            Picto(R.drawable.ic_progres, "Voir ma progression")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            val count = home.analysedGames
            Stat(
                "Précision moyenne",
                home.accuracy?.let { "$it %" } ?: "Pas de donnée",
                when {
                    count == null -> "lecture impossible"
                    count == 0 -> "aucune partie analysée cette semaine"
                    else -> "parties analysées : $count"
                }
            )
            val points = home.weekPoints
            val change = if (points != null && points.size > 1) points.last() - points.first() else null
            Stat(
                "Classement Blitz",
                home.blitz?.text() ?: "Pas de donnée",
                when {
                    points == null -> "historique indisponible"
                    change == null -> "pas d'évolution à afficher"
                    else -> "%+d en 7 jours".format(change)
                }
            )
        }
        home.weekPoints?.takeIf { it.size > 1 }?.let { Sparkline(it) }
    }
    LichessTile()
    TextButton(onClick = onRefresh) { Text("Actualiser") }
}

@Composable
internal fun ResultBar(wins: Int, draws: Int, losses: Int) {
    Row(Modifier.fillMaxWidth().height(12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(wins to Green, draws to DrawGrey, losses to Red)
            .filter { it.first > 0 }
            .forEach { (n, color) ->
                Box(Modifier.weight(n.toFloat()).fillMaxHeight().clip(RoundedCornerShape(6.dp)).background(color))
            }
    }
}

@Composable
private fun Sparkline(points: List<Int>) {
    Canvas(Modifier.fillMaxWidth().height(56.dp).padding(4.dp)) {
        val min = points.min()
        val range = (points.max() - min).coerceAtLeast(1)
        fun at(i: Int) = Offset(
            size.width * i / (points.size - 1),
            size.height * (1f - (points[i] - min).toFloat() / range)
        )
        for (i in 1 until points.size) {
            drawLine(Coral, at(i - 1), at(i), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}

/** Bouton pêche : bien visible, sans concurrencer le bouton principal corail. */
@Composable
private fun SoftButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Peach, contentColor = Navy),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Menu(onOpen: (String) -> Unit, onLogout: () -> Unit, onClose: () -> Unit) {
    LichessTile()
    Panel {
        Title("Mon compte")
        SoftButton("Se déconnecter", onLogout)
    }
    Panel {
        Title("Aide")
        Text("Tes données : ce que l'application lit, et où ça reste")
        SoftButton("Voir l'aide ›") { onOpen("help") }
    }
    Panel {
        Title("À propos")
        Text("Version ${BuildConfig.VERSION_NAME}")
        Text("© 2026 XavierRo · CC BY-NC 4.0")
        Text("Code écrit avec Claude (Anthropic).")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SoftButton("Nouveautés ›") { onOpen("news") }
            SoftButton("CGU ›") { onOpen("terms") }
        }
    }
    SoftButton("Fermer l'application", onClose)
}
