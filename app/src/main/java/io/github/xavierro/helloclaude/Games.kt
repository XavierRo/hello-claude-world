package io.github.xavierro.helloclaude

import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class GameResult(val label: String) { WIN("Victoire"), DRAW("Nulle"), LOSS("Défaite") }

/** Une partie terminée, réduite à ce que la liste affiche. */
data class Game(
    val id: String,
    val createdAt: Long,
    val speed: String,
    val variant: String,
    val clock: String,
    val opening: String,
    val opponent: String,
    val white: Boolean,
    val result: GameResult,
    val analysed: Boolean,
    val accuracy: Int?,
    val openingAccuracy: Int? = null,
    val middleAccuracy: Int? = null,
    val endAccuracy: Int? = null,
    val inaccuracies: Int? = null,
    val mistakes: Int? = null,
    val blunders: Int? = null,
    /** Code ECO de l'ouverture, ex. C45. */
    val eco: String = ""
) {
    fun date(): LocalDate = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate()

    fun toJson(): String = JSONObject()
        .put("id", id).put("createdAt", createdAt).put("speed", speed).put("variant", variant)
        .put("clock", clock).put("opening", opening).put("opponent", opponent)
        .put("white", white).put("result", result.name).put("analysed", analysed)
        .put("accuracy", accuracy ?: -1)
        .put("openingAccuracy", openingAccuracy ?: -1).put("middleAccuracy", middleAccuracy ?: -1)
        .put("endAccuracy", endAccuracy ?: -1).put("inaccuracies", inaccuracies ?: -1)
        .put("mistakes", mistakes ?: -1).put("blunders", blunders ?: -1).put("eco", eco)
        .toString()

    companion object {
        fun fromCache(line: String): Game = JSONObject(line).run {
            Game(
                getString("id"), getLong("createdAt"), getString("speed"), getString("variant"),
                getString("clock"), getString("opening"), getString("opponent"), getBoolean("white"),
                GameResult.valueOf(getString("result")), getBoolean("analysed"),
                count("accuracy"), count("openingAccuracy"), count("middleAccuracy"), count("endAccuracy"),
                count("inaccuracies"), count("mistakes"), count("blunders"),
                optString("eco")
            )
        }

        /** null si absent, y compris dans une copie faite par une version précédente. */
        private fun JSONObject.count(name: String): Int? = optInt(name, -1).takeIf { it >= 0 }

        /** Ligne de l'export Lichess ; null si la partie n'a pas de résultat. */
        fun fromLichess(line: String, userId: String): Game? {
            val json = JSONObject(line)
            if (json.optString("status") in listOf("created", "started", "aborted", "noStart", "unknownFinish")) return null
            val players = json.getJSONObject("players")
            val white = players.getJSONObject("white").optJSONObject("user")?.optString("id") == userId
            val me = players.getJSONObject(if (white) "white" else "black")
            val other = players.getJSONObject(if (white) "black" else "white")
            val winner = json.optString("winner")
            val analysis = me.optJSONObject("analysis")
            val clock = json.optJSONObject("clock")
            return Game(
                id = json.getString("id"),
                createdAt = json.getLong("createdAt"),
                speed = json.optString("speed"),
                variant = json.optString("variant", "standard"),
                clock = clock?.let { clockText(it.getInt("initial"), it.getInt("increment")) } ?: "",
                opening = json.optJSONObject("opening")?.optString("name") ?: "",
                opponent = other.optJSONObject("user")?.optString("name")
                    ?: if (other.has("aiLevel")) "Ordinateur niveau ${other.getInt("aiLevel")}" else "Anonyme",
                white = white,
                result = when {
                    winner.isEmpty() -> GameResult.DRAW
                    (winner == "white") == white -> GameResult.WIN
                    else -> GameResult.LOSS
                },
                analysed = analysis != null,
                accuracy = analysis?.count("accuracy"),
                openingAccuracy = analysis?.optJSONObject("phases")?.count("opening"),
                middleAccuracy = analysis?.optJSONObject("phases")?.count("middlegame"),
                endAccuracy = analysis?.optJSONObject("phases")?.count("endgame"),
                inaccuracies = analysis?.count("inaccuracy"),
                mistakes = analysis?.count("mistake"),
                blunders = analysis?.count("blunder"),
                eco = json.optJSONObject("opening")?.optString("eco") ?: ""
            )
        }

        private fun clockText(initial: Int, increment: Int): String {
            val start = when (initial) {
                15 -> "¼"
                30 -> "½"
                45 -> "¾"
                90 -> "1,5"
                else -> "${initial / 60}"
            }
            return "$start+$increment"
        }
    }
}

/** Version des données gardées : à augmenter quand un champ oblige à tout relire. */
private const val FORMAT = "2"

/** [lastSync] : date de la dernière lecture de Lichess, null s'il faut tout relire. */
data class Cache(val games: List<Game> = emptyList(), val lastSync: Long? = null)

/** Copie des parties sur la tablette, une par ligne. */
class GameStore(directory: File) {
    private val file = File(directory, "games.ndjson")

    /** La première ligne indique à qui appartiennent les parties, le format et la date de lecture. */
    fun load(userId: String): Cache = runCatching {
        file.useLines { lines ->
            val iterator = lines.iterator()
            if (!iterator.hasNext()) return@useLines Cache()
            val header = iterator.next().split('\t')
            if (header[0] != userId) return@useLines Cache()
            val lastSync = if (header.getOrNull(1) == FORMAT) header.getOrNull(2)?.toLongOrNull() else null
            Cache(iterator.asSequence().map { Game.fromCache(it) }.toList(), lastSync)
        }
    }.getOrDefault(Cache())

    fun save(userId: String, games: List<Game>, syncedAt: Long) {
        val temporary = File(file.parentFile, "games.tmp")
        temporary.bufferedWriter().use { out ->
            out.appendLine("$userId\t$FORMAT\t$syncedAt")
            games.forEach { out.appendLine(it.toJson()) }
        }
        check(temporary.renameTo(file)) { "enregistrement impossible" }
    }

    fun clear() {
        file.delete()
    }
}

enum class Period(val label: String, val days: Long?) {
    ALL("Tout", null), WEEK("7 jours", 7), MONTH("30 jours", 30), YEAR("12 mois", 365)
}

enum class Cadence(val label: String, val speeds: List<String>) {
    ALL("Toutes", emptyList()),
    BULLET("Bullet", listOf("ultraBullet", "bullet")),
    BLITZ("Blitz", listOf("blitz")),
    RAPID("Rapide", listOf("rapid")),
    CLASSICAL("Classique", listOf("classical")),
    CORRESPONDENCE("Correspondance", listOf("correspondence"))
}

enum class Outcome(val label: String, val result: GameResult?) {
    ALL("Tous", null), WINS("Victoires", GameResult.WIN), DRAWS("Nulles", GameResult.DRAW), LOSSES("Défaites", GameResult.LOSS)
}

enum class Side(val label: String, val white: Boolean?) {
    BOTH("Les deux", null), WHITE("Blancs", true), BLACK("Noirs", false)
}

enum class Analysis(val label: String, val analysed: Boolean?) {
    ALL("Toutes", null), DONE("Analysées", true), NOT_DONE("Non analysées", false)
}

data class Filters(
    val period: Period = Period.ALL,
    val cadence: Cadence = Cadence.ALL,
    val outcome: Outcome = Outcome.ALL,
    val side: Side = Side.BOTH,
    val analysis: Analysis = Analysis.ALL,
    val opponent: String = ""
) {
    fun apply(games: List<Game>): List<Game> {
        val from = period.days?.let { LocalDate.now().minusDays(it - 1) }
        val name = opponent.trim()
        return games.filter { game ->
            (from == null || !game.date().isBefore(from)) &&
                (cadence == Cadence.ALL || game.speed in cadence.speeds) &&
                (outcome.result == null || game.result == outcome.result) &&
                (side.white == null || game.white == side.white) &&
                (analysis.analysed == null || game.analysed == analysis.analysed) &&
                (name.isEmpty() || game.opponent.contains(name, ignoreCase = true))
        }
    }
}
