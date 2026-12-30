package io.github.xavierro.helloclaude

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CancellationException

private const val HOST = "https://lichess.org"
private const val CLIENT_ID = "io.github.xavierro.helloclaude"
const val REDIRECT = "io.github.xavierro.helloclaude://oauth"

class HttpError(val code: Int) : Exception("Lichess a répondu $code")

data class Rating(val value: Int, val provisional: Boolean)

data class Home(
    val userId: String,
    val username: String,
    val flair: Bitmap?,
    val playSeconds: Long,
    val blitz: Rating?,
    val rapid: Rating?,
    val all: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    /** null : historique indisponible */
    val weekPoints: List<Int>?,
    val accuracy: Int?,
    val analysedGames: Int?
)

/** Connexion OAuth avec PKCE et lecture de l'API Lichess. */
class Lichess(context: Context) {
    private val prefs = context.getSharedPreferences("lichess", Context.MODE_PRIVATE)

    val token: String? get() = prefs.getString("token", null)

    private fun random(): String {
        val bytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        return base64(bytes)
    }

    private fun base64(bytes: ByteArray) =
        Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

    fun authorizationUri(): Uri {
        val verifier = random()
        val state = random()
        prefs.edit().putString("verifier", verifier).putString("state", state).apply()
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())
        return Uri.parse("$HOST/oauth").buildUpon()
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("client_id", CLIENT_ID)
            .appendQueryParameter("redirect_uri", REDIRECT)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", base64(digest))
            .appendQueryParameter("state", state)
            .build()
    }

    /** Échange le code reçu contre un jeton. À appeler hors du fil principal. */
    fun finishLogin(redirect: Uri) {
        val expected = prefs.getString("state", null)
        val verifier = prefs.getString("verifier", null)
        val code = redirect.getQueryParameter("code")
        if (code == null || verifier == null || redirect.getQueryParameter("state") != expected) {
            throw IllegalStateException("Connexion annulée")
        }
        val form = Uri.Builder()
            .appendQueryParameter("grant_type", "authorization_code")
            .appendQueryParameter("code", code)
            .appendQueryParameter("code_verifier", verifier)
            .appendQueryParameter("redirect_uri", REDIRECT)
            .appendQueryParameter("client_id", CLIENT_ID)
            .build().encodedQuery!!
        val connection = URL("$HOST/api/token").openConnection() as HttpURLConnection
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        connection.outputStream.use { it.write(form.toByteArray()) }
        val body = read(connection)
        prefs.edit().putString("token", JSONObject(body).getString("access_token"))
            .remove("verifier").remove("state").apply()
    }

    /** Oublie le jeton sur la tablette et demande à Lichess de le révoquer. */
    fun logout() {
        val old = token
        prefs.edit().clear().apply()
        if (old != null) runCatching {
            val connection = URL("$HOST/api/token").openConnection() as HttpURLConnection
            connection.requestMethod = "DELETE"
            connection.setRequestProperty("Authorization", "Bearer $old")
            read(connection)
        }
    }

    private fun read(connection: HttpURLConnection): String {
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw HttpError(code)
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun get(path: String, accept: String = "application/json"): String {
        val connection = URL("$HOST$path").openConnection() as HttpURLConnection
        connection.setRequestProperty("Accept", accept)
        token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        return read(connection)
    }

    fun loadHome(): Home {
        val account = JSONObject(get("/api/account"))
        val id = account.getString("id")
        val username = account.getString("username")
        val count = account.getJSONObject("count")
        val perfs = account.getJSONObject("perfs")
        val blitz = rating(perfs, "blitz")
        val history = runCatching { weekPoints(username) }.getOrNull()
        val accuracies = runCatching { weekAccuracies(id, username) }.getOrNull()
        return Home(
            userId = id,
            username = username,
            flair = flair(account.optString("flair")),
            playSeconds = account.optJSONObject("playTime")?.optLong("total") ?: 0,
            blitz = blitz,
            rapid = rating(perfs, "rapid"),
            all = count.getInt("all"),
            wins = count.getInt("win"),
            draws = count.getInt("draw"),
            losses = count.getInt("loss"),
            weekPoints = history,
            accuracy = accuracies?.takeIf { it.isNotEmpty() }?.average()?.let { Math.round(it).toInt() },
            analysedGames = accuracies?.size
        )
    }

    private fun rating(perfs: JSONObject, name: String): Rating? {
        val perf = perfs.optJSONObject(name) ?: return null
        return Rating(perf.getInt("rating"), perf.optBoolean("prov"))
    }

    private fun weekStart(): LocalDate = LocalDate.now().minusDays(6)

    /** Classement Blitz avant la semaine, puis chaque jour joué pendant la semaine. */
    private fun weekPoints(username: String): List<Int> {
        val all = JSONArray(get("/api/user/$username/rating-history"))
        for (i in 0 until all.length()) {
            val series = all.getJSONObject(i)
            if (!series.getString("name").equals("Blitz", ignoreCase = true)) continue
            val points = series.getJSONArray("points")
            var before: Int? = null
            val week = mutableListOf<Int>()
            for (j in 0 until points.length()) {
                val p = points.getJSONArray(j)
                // Lichess compte les mois de 0 à 11
                val date = LocalDate.of(p.getInt(0), p.getInt(1) + 1, p.getInt(2))
                if (date.isBefore(weekStart())) before = p.getInt(3) else week.add(p.getInt(3))
            }
            return listOfNotNull(before) + week
        }
        return emptyList()
    }

    private fun weekAccuracies(id: String, username: String): List<Double> {
        val since = weekStart().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val lines = get(
            "/api/games/user/$username?since=$since&analysed=true&accuracy=true&moves=false",
            "application/x-ndjson"
        )
        return lines.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            val players = JSONObject(line).getJSONObject("players")
            listOf("white", "black").map { players.getJSONObject(it) }
                .firstOrNull { it.optJSONObject("user")?.optString("id") == id }
                ?.optJSONObject("analysis")
                ?.takeIf { it.has("accuracy") }
                ?.getDouble("accuracy")
        }.toList()
    }

    /**
     * Lit les parties manquantes et les analyses récentes, puis renvoie la liste complète,
     * la plus récente d'abord. À appeler hors du fil principal.
     */
    fun syncGames(
        userId: String,
        known: List<Game>,
        full: Boolean,
        cancelled: () -> Boolean,
        progress: (Int) -> Unit
    ): List<Game> {
        val games = known.associateBy { it.id }.toMutableMap()
        val path = "/api/games/user/$userId?moves=false&opening=true&accuracy=true&division=true"
        // Marge de 30 jours : une partie par correspondance peut finir longtemps après son début
        val since = known.takeUnless { full }?.maxOfOrNull { it.createdAt }?.let { "&since=${it - 30L * 86_400_000}" } ?: ""
        var received = 0
        fun add(line: String) {
            Game.fromLichess(line, userId)?.let { games[it.id] = it }
            if (++received % 50 == 0) progress(received)
        }
        stream(path + since, cancelled, ::add)
        // Une analyse demandée après coup doit aussi apparaître sur les anciennes parties
        if (since.isNotEmpty()) stream("$path&analysed=true", cancelled, ::add)
        return games.values.sortedByDescending { it.createdAt }
    }

    private fun stream(path: String, cancelled: () -> Boolean, onLine: (String) -> Unit) {
        val connection = URL("$HOST$path").openConnection() as HttpURLConnection
        connection.setRequestProperty("Accept", "application/x-ndjson")
        token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
        connection.connectTimeout = 15_000
        connection.readTimeout = 60_000
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw HttpError(code)
            connection.inputStream.bufferedReader().useLines { lines ->
                for (line in lines) {
                    if (cancelled()) throw CancellationException()
                    if (line.isNotBlank()) onLine(line)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun flair(name: String): Bitmap? = if (name.isBlank()) null else runCatching {
        URL("https://lichess1.org/assets/flair/img/$name.webp").openStream()
            .use { BitmapFactory.decodeStream(it) }
    }.getOrNull()
}
