package io.github.xavierro.helloclaude

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

private val Dot = Color(0xFFB5B8BD)

@Composable
fun rememberProgressFilters(): MutableState<ProgressFilters> = rememberSaveable(
    stateSaver = listSaver<ProgressFilters, String>(
        save = { listOf(it.span.name, it.cadence.name, it.side.name, it.opening) },
        restore = { ProgressFilters(Span.valueOf(it[0]), Cadence.valueOf(it[1]), Side.valueOf(it[2]), it[3]) }
    )
) { mutableStateOf(ProgressFilters()) }

@Composable
fun ProgressContent(state: GamesState, filters: MutableState<ProgressFilters>, onSync: (Boolean) -> Unit) {
    LaunchedEffect(state.synced) { if (!state.synced) onSync(false) }
    val current = filters.value
    val games = remember(state.games, current) { current.apply(state.games) }
    val previous = remember(state.games, current) { current.previous(state.games) }
    val buckets = remember(games) { buckets(games) }
    val openings = remember(state.games) {
        state.games.filter { it.analysed && it.variant == "standard" }
            .map { it.openingFamily() }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    if (state.syncing) {
        LinearProgressIndicator(Modifier.fillMaxWidth(), color = Coral, trackColor = Peach)
        Text("Lecture de tes parties sur Lichess…", color = Grey)
    }
    state.error?.let { Text(it, color = Red) }

    Filtering(current, openings) { filters.value = it }

    if (games.size < MIN_GAMES) {
        if (!state.syncing) Panel {
            Title("Pas assez de données")
            Text(
                "Parties analysées avec ces filtres : ${games.size}. Il en faut au moins $MIN_GAMES. " +
                    "Élargis la période, ou demande des analyses sur lichess.org.",
                color = Grey
            )
        }
    } else {
        Accuracy(games, previous, buckets)
        Phases(games, buckets)
        Openings(games)
        FaultsPanel(games, buckets)
    }
    if (!state.syncing) TextButton(onClick = { onSync(true) }) { Text("Actualiser") }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filtering(filters: ProgressFilters, openings: List<String>, onChange: (ProgressFilters) -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Choice("Période", filters.span, Span.entries, { it.label }) { onChange(filters.copy(span = it)) }
        Choice("Cadence", filters.cadence, Cadence.entries, { it.label }) { onChange(filters.copy(cadence = it)) }
        Choice("Ouverture", filters.opening, listOf("") + openings, { it.ifEmpty { "Toutes" } }) {
            onChange(filters.copy(opening = it))
        }
        Choice("Couleur", filters.side, Side.entries, { it.label }) { onChange(filters.copy(side = it)) }
        if (filters != ProgressFilters()) TextButton(onClick = { onChange(ProgressFilters()) }) { Text("Effacer") }
    }
}

@Composable
private fun Note(text: String) = Text(text, color = Grey, style = MaterialTheme.typography.bodySmall)

@Composable
private fun Accuracy(games: List<Game>, previous: List<Game>, buckets: List<Bucket>) {
    val values = games.mapNotNull { it.accuracy }
    val now = average(values)
    val before = average(previous.mapNotNull { it.accuracy })
    Panel {
        Title("Précision moyenne")
        Text(now?.let { "$it %" } ?: "Pas de donnée", fontSize = 34.sp, fontWeight = FontWeight.Bold)
        val change = if (now != null && before != null) "%+d points sur la période précédente · ".format(now - before) else ""
        Note("${change}parties analysées : ${games.size}")
        val dots = buckets.map { bucket -> bucket.games.mapNotNull { it.accuracy } }
        if (values.isNotEmpty()) {
            val low = values.min() / 10 * 10
            val high = ((values.max() + 9) / 10 * 10).coerceAtLeast(low + 10)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.height(140.dp), verticalArrangement = Arrangement.SpaceBetween) {
                    Note("$high")
                    Note("${(high + low) / 2}")
                    Note("$low")
                }
                Column(Modifier.weight(1f)) {
                    Line(dots, low, high, Modifier.fillMaxWidth().height(140.dp), showDots = true)
                    Labels(buckets)
                }
            }
            Note("Points gris : parties · Ligne : moyenne de la période")
        }
    }
}

/** Une colonne par période ; la ligne relie les moyennes et saute les périodes vides. */
@Composable
private fun Line(values: List<List<Int>>, low: Int, high: Int, modifier: Modifier, showDots: Boolean) {
    Canvas(modifier.padding(vertical = 5.dp)) {
        val column = size.width / values.size
        fun y(value: Double) = (size.height * (1 - (value - low) / (high - low))).toFloat()
        if (showDots) {
            listOf(0f, size.height / 2, size.height).forEach {
                drawLine(Color(0xFFE7E7E7), Offset(0f, it), Offset(size.width, it))
            }
            values.forEachIndexed { i, games ->
                // Les parties d'une même période sont étalées pour rester visibles
                games.forEachIndexed { j, value ->
                    val x = column * (i + 0.2f + 0.6f * (j + 0.5f) / games.size)
                    drawCircle(Dot, 3.dp.toPx(), Offset(x, y(value.toDouble())))
                }
            }
        }
        val means = values.mapIndexedNotNull { i, games ->
            if (games.isEmpty()) null else Offset(column * (i + 0.5f), y(games.average()))
        }
        means.zipWithNext { a, b -> drawLine(Navy, a, b, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round) }
        means.lastOrNull()?.let {
            drawCircle(Color.White, 6.dp.toPx(), it)
            drawCircle(Coral, 4.dp.toPx(), it)
        }
    }
}

@Composable
private fun Labels(buckets: List<Bucket>) {
    Row(Modifier.fillMaxWidth()) {
        buckets.forEachIndexed { i, bucket ->
            // Une étiquette sur deux quand la place manque
            val shown = buckets.size <= 6 || (buckets.size - 1 - i) % 2 == 0
            Text(
                if (shown) bucket.label else "", color = Grey, fontSize = 11.sp, maxLines = 1,
                softWrap = false, overflow = TextOverflow.Visible, textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun Phases(games: List<Game>, buckets: List<Bucket>) {
    Panel {
        Title("Par phase de jeu")
        val all = Phase.entries.flatMap { phase -> games.mapNotNull(phase.of) }
        if (all.isEmpty()) {
            Note("Aucune précision par phase reçue pour ces parties.")
            return@Panel
        }
        // Même échelle pour les trois courbes
        val series = Phase.entries.map { phase -> buckets.map { it.games.mapNotNull(phase.of) } }
        val means = series.flatten().filter { it.isNotEmpty() }.map { it.average() }
        val low = means.min().toInt() / 10 * 10
        val high = (means.max().toInt() / 10 * 10 + 10).coerceAtMost(100).coerceAtLeast(low + 10)
        Phase.entries.forEachIndexed { index, phase ->
            val values = games.mapNotNull(phase.of)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.width(110.dp)) {
                    Text(phase.label)
                    Note("parties : ${values.size}")
                }
                Line(series[index], low, high, Modifier.weight(1f).height(40.dp), showDots = false)
                Text(
                    average(values)?.let { "$it %" } ?: "—", fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End, modifier = Modifier.width(52.dp)
                )
            }
        }
        val weakest = Phase.entries.mapNotNull { phase -> average(games.mapNotNull(phase.of))?.let { phase to it } }
        if (weakest.size > 1) {
            val (phase, value) = weakest.minBy { it.second }
            Text(
                "À travailler : ${phase.label.lowercase(Locale.FRANCE)} ($value %)",
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Peach).padding(12.dp)
            )
        }
    }
}

@Composable
private fun Openings(games: List<Game>) {
    // Les cinq ouvertures les plus jouées, de la mieux à la moins bien jouée
    val rows = games.filter { it.accuracy != null && it.openingFamily().isNotEmpty() }
        .groupBy { it.openingFamily() }.entries
        .sortedByDescending { it.value.size }.take(5)
        .map { (name, list) -> Triple(name, list.mapNotNull { it.accuracy }.average(), list.size) }
        .sortedByDescending { it.second }
    if (rows.isEmpty()) return
    Panel {
        Title("Par ouverture")
        rows.forEach { (name, mean, count) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("${Math.round(mean)} % ($count)")
                }
                Box(
                    Modifier.fillMaxWidth((mean / 100).toFloat()).height(10.dp)
                        .clip(RoundedCornerShape(4.dp)).background(Navy)
                )
            }
        }
        Note("Précision moyenne, nombre de parties entre parenthèses")
    }
}

private fun Double.oneDecimal() = String.format(Locale.FRANCE, "%.1f", this)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FaultsPanel(games: List<Game>, buckets: List<Bucket>) {
    val columns = buckets.map { Faults.of(it.games) }
    val max = columns.maxOfOrNull { it?.total ?: 0.0 } ?: 0.0
    val overall = Faults.of(games) ?: return
    Panel {
        Title("Fautes par partie")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("Gaffes" to Navy, "Erreurs" to Coral, "Imprécisions" to Peach).forEach { (label, color) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).background(color))
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (max > 0) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            columns.forEach { faults ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (faults != null) {
                        Text(faults.total.oneDecimal(), fontSize = 11.sp, maxLines = 1, softWrap = false)
                        listOf(faults.inaccuracies to Peach, faults.mistakes to Coral, faults.blunders to Navy)
                            .forEach { (value, color) ->
                                Box(
                                    Modifier.padding(top = 2.dp).width(20.dp)
                                        .height((140 * value / max).toFloat().dp).background(color)
                                )
                            }
                    }
                }
            }
        }
        Labels(buckets)
        Note("Moyenne sur les filtres choisis")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            listOf("gaffes" to overall.blunders, "erreurs" to overall.mistakes, "imprécisions" to overall.inaccuracies)
                .forEach { (label, value) ->
                    Column {
                        Text(value.oneDecimal(), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Note(label)
                    }
                }
        }
    }
}
