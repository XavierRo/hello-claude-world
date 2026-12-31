package io.github.xavierro.helloclaude

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun rememberGamesFilters(): MutableState<Filters> = rememberSaveable(
    stateSaver = listSaver<Filters, String>(
        save = { listOf(it.period.name, it.cadence.name, it.outcome.name, it.side.name, it.analysis.name) },
        restore = {
            Filters(
                Period.valueOf(it[0]), Cadence.valueOf(it[1]), Outcome.valueOf(it[2]),
                Side.valueOf(it[3]), Analysis.valueOf(it[4])
            )
        }
    )
) { mutableStateOf(Filters()) }

/**
 * Liste défilante, filtres figés en haut et dernière recherche figée en bas.
 * La synthèse est figée aussi sur tablette ; sur téléphone elle défile, pour laisser la place aux parties.
 */
@Composable
fun GamesContent(
    state: GamesState,
    filters: MutableState<Filters>,
    list: LazyListState,
    onSync: (Boolean) -> Unit,
    onOpen: (Game) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(state.synced) { if (!state.synced) onSync(false) }
    val scope = rememberCoroutineScope()
    val current = filters.value
    val filtered = remember(state.games, current) { current.apply(state.games) }
    val scrolled by remember(list) { derivedStateOf { list.firstVisibleItemIndex > 5 } }

    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 600.dp
        val pinned = wide && maxHeight >= 500.dp
        Column(
            Modifier.widthIn(max = 948.dp).fillMaxSize().padding(horizontal = if (wide) 24.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (state.online) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(), color = Coral, trackColor = Peach)
                    Text(
                        if (state.received == 0) "Lecture de tes parties sur Lichess…"
                        else "Lecture de tes parties sur Lichess… ${state.received} reçues",
                        color = Grey
                    )
                }
                state.error?.let { Text(it, color = Red) }
                if (pinned) Summary(filtered)
                FilterBar(current) {
                    filters.value = it
                    scope.launch { list.scrollToItem(0) }
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    state = list,
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!pinned) item { Summary(filtered) }
                    if (filtered.isEmpty() && !state.syncing) item {
                        Text(
                            if (state.games.isEmpty()) "Aucune partie à afficher."
                            else "Aucune partie ne correspond à ces filtres.",
                            color = Grey
                        )
                    }
                    items(filtered) { GameRow(it, wide, onOpen) }
                }
                if (scrolled) FilledTonalButton(
                    onClick = { scope.launch { list.scrollToItem(0) } },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Navy, contentColor = Color.White)
                ) { Text("↑ Haut de la liste") }
            }
            SyncFooter(state, onSync)
        }
    }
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

/** Une seule ligne, qui défile de côté quand l'écran est étroit. */
@Composable
private fun FilterBar(filters: Filters, onChange: (Filters) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Choice("Période", filters.period, Period.entries, { it.label }) { onChange(filters.copy(period = it)) }
        Choice("Cadence", filters.cadence, Cadence.entries, { it.label }) { onChange(filters.copy(cadence = it)) }
        Choice("Résultat", filters.outcome, Outcome.entries, { it.label }) { onChange(filters.copy(outcome = it)) }
        Choice("Couleur", filters.side, Side.entries, { it.label }) { onChange(filters.copy(side = it)) }
        Choice("Analyse", filters.analysis, Analysis.entries, { it.label }) { onChange(filters.copy(analysis = it)) }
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SyncFooter(state: GamesState, onSync: (Boolean) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.Center
    ) {
        state.lastSync?.let {
            val date = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).format(syncDate)
            Text(
                "Dernière recherche le $date", color = Grey, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
        if (!state.syncing) TextButton(onClick = { onSync(true) }) {
            Text("Actualiser", textDecoration = TextDecoration.Underline)
        }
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
private fun AccuracyGauge(accuracy: Int, wide: Boolean) {
    val value = accuracy.coerceIn(0, 100)
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(Color(0xFFEEEEEE))
            .height(IntrinsicSize.Min),
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.matchParentSize()) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(value / 100f).background(Color.hsv(value * 1.2f, 0.55f, 0.93f)))
        }
        Text(
            if (wide) "Précision $accuracy %" else "$accuracy %", style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(vertical = 4.dp)
        )
    }
}

@Composable
private fun DateText(date: String, modifier: Modifier) =
    Text(date, color = Grey, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = modifier)

@Composable
private fun AccuracyCell(game: Game, wide: Boolean, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        val accuracy = game.accuracy
        if (accuracy != null) AccuracyGauge(accuracy, wide)
        else Text(
            if (game.analysed) "Analysée" else "Non analysée",
            color = Grey, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameRow(game: Game, wide: Boolean, onOpen: (Game) -> Unit) {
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
            horizontalArrangement = Arrangement.spacedBy(if (wide) 16.dp else 10.dp)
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
            }
            // Deux colonnes sur tablette, une seule sur téléphone
            if (wide) {
                DateText(date, Modifier.width(96.dp))
                AccuracyCell(game, true, Modifier.width(140.dp))
            } else Column(Modifier.width(76.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DateText(date, Modifier.fillMaxWidth())
                AccuracyCell(game, false, Modifier.fillMaxWidth())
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
