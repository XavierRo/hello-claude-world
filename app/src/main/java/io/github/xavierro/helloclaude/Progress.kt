package io.github.xavierro.helloclaude

import java.time.LocalDate
import java.time.YearMonth

/** En dessous, une moyenne ne veut rien dire : on ne l'affiche pas. */
const val MIN_GAMES = 5

enum class Span(val label: String, val months: Long?) {
    QUARTER("3 mois", 3), HALF("6 mois", 6), YEAR("12 mois", 12), ALL("Tout", null)
}

enum class Phase(val label: String, val of: (Game) -> Int?) {
    OPENING("Ouverture", { it.openingAccuracy }),
    MIDDLE("Milieu de jeu", { it.middleAccuracy }),
    END("Finale", { it.endAccuracy })
}

/** « Scotch Game: Classical Variation » devient « Scotch Game ». */
fun Game.openingFamily(): String = opening.substringBefore(':').trim()

data class ProgressFilters(
    val span: Span = Span.YEAR,
    val cadence: Cadence = Cadence.ALL,
    val side: Side = Side.BOTH,
    /** Vide : toutes les ouvertures. */
    val opening: String = ""
) {
    private fun matches(game: Game) =
        game.analysed && game.variant == "standard" &&
            (cadence == Cadence.ALL || game.speed in cadence.speeds) &&
            (side.white == null || game.white == side.white) &&
            (opening.isEmpty() || game.openingFamily() == opening)

    private fun from(today: LocalDate) = span.months?.let { today.minusMonths(it) }

    fun apply(games: List<Game>, today: LocalDate = LocalDate.now()): List<Game> {
        val from = from(today)
        return games.filter { matches(it) && (from == null || it.date().isAfter(from)) }
    }

    /** La période de même durée juste avant ; vide pour « Tout ». */
    fun previous(games: List<Game>, today: LocalDate = LocalDate.now()): List<Game> {
        val months = span.months ?: return emptyList()
        val end = today.minusMonths(months)
        val start = end.minusMonths(months)
        return games.filter { matches(it) && it.date().isAfter(start) && !it.date().isAfter(end) }
    }
}

/** Moyenne arrondie ; null sous [minimum] valeurs. */
fun average(values: List<Int>, minimum: Int = MIN_GAMES): Int? =
    if (values.size < minimum.coerceAtLeast(1)) null else Math.round(values.average()).toInt()

/** Les parties d'un mois, d'un trimestre ou d'une année. */
data class Bucket(val label: String, val games: List<Game>)

private val monthNames = listOf(
    "janv.", "févr.", "mars", "avr.", "mai", "juin", "juil.", "août", "sept.", "oct.", "nov.", "déc."
)

/**
 * Découpe de la première à la dernière partie, périodes vides comprises.
 * Au mois, ou au trimestre puis à l'année pour garder au plus 12 colonnes.
 */
fun buckets(games: List<Game>): List<Bucket> {
    if (games.isEmpty()) return emptyList()
    fun index(date: LocalDate) = date.year * 12 + date.monthValue - 1
    val indexed = games.map { index(it.date()) to it }
    val first = indexed.minOf { it.first }
    val last = indexed.maxOf { it.first }
    val step = listOf(1, 3).firstOrNull { last / it - first / it < 12 } ?: 12
    val grouped = indexed.groupBy({ it.first / step }, { it.second })
    return (first / step..last / step).map { key ->
        val month = YearMonth.of(key * step / 12, key * step % 12 + 1)
        val year = "%02d".format(month.year % 100)
        val label = when (step) {
            1 -> monthNames[month.monthValue - 1]
            3 -> "T${(month.monthValue - 1) / 3 + 1} $year"
            else -> "${month.year}"
        }
        Bucket(label, grouped[key].orEmpty())
    }
}

/** Fautes moyennes par partie. */
data class Faults(val blunders: Double, val mistakes: Double, val inaccuracies: Double) {
    val total get() = blunders + mistakes + inaccuracies

    companion object {
        fun of(games: List<Game>): Faults? {
            val counted = games.filter { it.blunders != null && it.mistakes != null && it.inaccuracies != null }
            if (counted.isEmpty()) return null
            return Faults(
                counted.sumOf { it.blunders!! }.toDouble() / counted.size,
                counted.sumOf { it.mistakes!! }.toDouble() / counted.size,
                counted.sumOf { it.inaccuracies!! }.toDouble() / counted.size
            )
        }
    }
}
