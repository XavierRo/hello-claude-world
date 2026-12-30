package io.github.xavierro.helloclaude

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PAGE_SIZE = 6

/** Filtres et page affichée. */
class GamesView(filters: Filters, page: Int) {
    var page by mutableIntStateOf(page)
    private var current by mutableStateOf(filters)

    /** Changer un filtre ramène à la première page. */
    var filters: Filters
        get() = current
        set(value) {
            current = value
            page = 0
        }
}

@Composable
fun rememberGamesView(): GamesView = rememberSaveable(
    saver = listSaver(
        save = {
            val f = it.filters
            listOf(f.period.name, f.cadence.name, f.outcome.name, f.side.name, f.analysis.name, f.opponent, it.page)
        },
        restore = {
            GamesView(
                Filters(
                    Period.valueOf(it[0] as String), Cadence.valueOf(it[1] as String),
                    Outcome.valueOf(it[2] as String), Side.valueOf(it[3] as String),
                    Analysis.valueOf(it[4] as String), it[5] as String
                ),
                it[6] as Int
            )
        }
    )
) { GamesView(Filters(), 0) }

@Composable
fun GamesContent(state: GamesState, view: GamesView, onSync: (Boolean) -> Unit, onOpen: (Game) -> Unit) {
    LaunchedEffect(state.synced) { if (!state.synced) onSync(false) }
    val filters = view.filters
    val filtered = remember(state.games, filters) { filters.apply(state.games) }

    if (state.online) {
        LinearProgressIndicator(Modifier.fillMaxWidth(), color = Coral, trackColor = Peach)
        Text(
            if (state.received == 0) "Lecture de tes parties sur Lichess…"
            else "Lecture de tes parties sur Lichess… ${state.received} reçues",
            color = Grey
        )
    }
    state.error?.let { Text(it, color = Red) }

    Summary(filtered)
    FilterBar(filters) { view.filters = it }

    val pages = ((filtered.size + PAGE_SIZE - 1) / PAGE_SIZE).coerceAtLeast(1)
    val page = view.page.coerceIn(0, pages - 1)
    if (filtered.isEmpty()) {
        if (!state.syncing) Text(
            if (state.games.isEmpty()) "Aucune partie à afficher." else "Aucune partie ne correspond à ces filtres.",
            color = Grey
        )
    } else {
        val first = page * PAGE_SIZE
        val shown = filtered.drop(first).take(PAGE_SIZE)
        shown.forEach { GameRow(it, onOpen) }
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { view.page = page - 1 }, enabled = page > 0) { Text("Précédent") }
            Text("%,d à %,d sur %,d".format(first + 1, first + shown.size, filtered.size), color = Navy)
            OutlinedButton(onClick = { view.page = page + 1 }, enabled = page < pages - 1) { Text("Suivant") }
        }
    }
    SyncFooter(state, onSync)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Summary(games: List<Game>) {
    val wins = games.count { it.result == GameResult.WIN }
    val draws = games.count { it.result == GameResult.DRAW }
    val losses = games.size - wins - draws
    fun percent(n: Int) = "${Math.round(n * 100f / games.size.coerceAtLeast(1))} %"
    Panel {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Title("%,d parties".format(games.size))
            Spacer(Modifier.weight(1f))
            Count("Victoires", wins, percent(wins))
            Count("Nulles", draws, percent(draws))
            Count("Défaites", losses, percent(losses))
        }
        ResultBar(wins, draws, losses)
    }
}

@Composable
private fun Count(label: String, value: Int, percent: String) {
    Column {
        Text(label, color = Grey, style = MaterialTheme.typography.bodySmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("%,d".format(value), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.alignByBaseline())
            Text(percent, color = Grey, style = MaterialTheme.typography.bodySmall, modifier = Modifier.alignByBaseline())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterBar(filters: Filters, onChange: (Filters) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Choice("Période", filters.period, Period.entries, { it.label }) { onChange(filters.copy(period = it)) }
        Choice("Cadence", filters.cadence, Cadence.entries, { it.label }) { onChange(filters.copy(cadence = it)) }
        Choice("Résultat", filters.outcome, Outcome.entries, { it.label }) { onChange(filters.copy(outcome = it)) }
        Choice("Couleur", filters.side, Side.entries, { it.label }) { onChange(filters.copy(side = it)) }
        Choice("Analyse", filters.analysis, Analysis.entries, { it.label }) { onChange(filters.copy(analysis = it)) }
        OutlinedTextField(
            value = filters.opponent,
            onValueChange = { onChange(filters.copy(opponent = it)) },
            label = { Text("Adversaire") },
            singleLine = true,
            modifier = Modifier.widthIn(min = 180.dp)
        )
        if (filters != Filters()) TextButton(onClick = { onChange(Filters()) }) { Text("Effacer") }
    }
}

@Composable
internal fun <T> Choice(title: String, selected: T, options: List<T>, label: (T) -> String, onSelect: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(title, color = Grey, style = MaterialTheme.typography.bodySmall)
        Box {
            OutlinedButton(
                onClick = { open = true },
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Navy),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Navy)
            ) { Text("${label(selected)}  ▾") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(label(option)) },
                        onClick = {
                            open = false
                            onSelect(option)
                        }
                    )
                }
            }
        }
    }
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.FRANCE)
private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRANCE)
private val syncDate = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.FRANCE)

/** Date de la dernière lecture de Lichess, et le lien pour la relancer. */
@Composable
internal fun SyncFooter(state: GamesState, onSync: (Boolean) -> Unit) {
    state.lastSync?.let {
        val date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(syncDate)
        Text("Dernière recherche le $date", color = Grey, style = MaterialTheme.typography.bodySmall)
    }
    if (!state.syncing) TextButton(onClick = { onSync(true) }) {
        Text("Actualiser", textDecoration = TextDecoration.Underline)
    }
}

private val speedNames = mapOf(
    "ultraBullet" to "UltraBullet", "bullet" to "Bullet", "blitz" to "Blitz",
    "rapid" to "Rapide", "classical" to "Classique", "correspondence" to "Correspondance"
)

private fun speedIcon(speed: String) = when (speed) {
    "ultraBullet", "bullet" -> R.drawable.ic_speed_bullet
    "blitz" -> R.drawable.ic_speed_blitz
    "classical" -> R.drawable.ic_speed_classical
    "correspondence" -> R.drawable.ic_speed_correspondence
    else -> R.drawable.ic_speed_rapid
}

/** Pictogramme en couleurs suivi du texte qu'il illustre. */
@Composable
private fun Tag(icon: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(painterResource(icon), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(22.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}

/** Jauge de précision : rouge à 0, jaune au milieu, verte à 100. */
@Composable
private fun AccuracyGauge(accuracy: Int) {
    val value = accuracy.coerceIn(0, 100)
    Box(
        Modifier.width(180.dp).clip(RoundedCornerShape(50)).background(Color(0xFFEEEEEE))
            .height(IntrinsicSize.Min),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(value / 100f).background(Color.hsv(value * 1.2f, 0.55f, 0.93f)))
        }
        Text(
            "Précision $accuracy %", style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameRow(game: Game, onOpen: (Game) -> Unit) {
    val color = when (game.result) {
        GameResult.WIN -> Green
        GameResult.DRAW -> DrawGrey
        GameResult.LOSS -> Red
    }
    val opening = if (game.variant != "standard") game.variant
        else listOf(game.eco, game.opening).filter { it.isNotEmpty() }.joinToString(" · ")
    val date = game.date().let { it.format(if (it.year == LocalDate.now().year) shortDate else fullDate) }

    Card(colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = Navy)) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.width(8.dp).fillMaxHeight().background(color))
            Column(Modifier.weight(1f).padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Tag(
                        speedIcon(game.speed),
                        listOf(speedNames[game.speed] ?: game.speed, game.clock).filter { it.isNotEmpty() }.joinToString(" ")
                    )
                    Tag(
                        if (game.white) R.drawable.ic_pawn_white else R.drawable.ic_pawn_black,
                        if (game.white) "Blancs" else "Noirs"
                    )
                }
                Text(
                    "${game.result.label} · ${game.opponent}", fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (opening.isNotEmpty()) Text(
                    opening, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(date, color = Grey, style = MaterialTheme.typography.bodySmall)
                val accuracy = game.accuracy
                if (accuracy != null) AccuracyGauge(accuracy)
                else Text(
                    if (game.analysed) "Analysée" else "Pas encore analysée",
                    color = Grey, style = MaterialTheme.typography.bodySmall
                )
            }
            FilledIconButton(
                onClick = { onOpen(game) },
                modifier = Modifier.padding(end = 12.dp).size(width = 68.dp, height = 60.dp),
                shape = RoundedCornerShape(12.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (game.analysed) Coral else Peach)
            ) {
                Icon(
                    painterResource(if (game.analysed) R.drawable.ic_view else R.drawable.ic_machine),
                    contentDescription = if (game.analysed) "Voir sur Lichess" else "Analyser sur Lichess",
                    tint = Color.Unspecified, modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}
