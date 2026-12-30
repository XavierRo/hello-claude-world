package io.github.xavierro.helloclaude

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.Executors

sealed interface Screen {
    data class Login(val message: String? = null) : Screen
    data object Loading : Screen
    data class Ready(val home: Home) : Screen
    data class Failed(val message: String) : Screen
}

data class GamesState(
    val games: List<Game> = emptyList(),
    val syncing: Boolean = false,
    /** Lecture en cours sur Lichess, et pas seulement de la copie locale. */
    val online: Boolean = false,
    val lastSync: Long? = null,
    val received: Int = 0,
    val synced: Boolean = false,
    val error: String? = null
)

class MainActivity : ComponentActivity() {
    private lateinit var lichess: Lichess
    private var screen by mutableStateOf<Screen>(Screen.Loading)
    private val network = Executors.newSingleThreadExecutor()
    private lateinit var store: GameStore
    private var games by mutableStateOf(GamesState())
    /** Change à chaque déconnexion ou fermeture : la lecture en cours s'arrête. */
    @Volatile private var session = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        lichess = Lichess(applicationContext)
        store = GameStore(filesDir)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Navy, background = Background)) {
                App(
                    screen = screen,
                    games = games,
                    onSync = ::syncGames,
                    onOpenGame = ::openGame,
                    onLogin = ::login,
                    onRetry = ::load,
                    onLogout = ::logout,
                    onClose = { finishAndRemoveTask() }
                )
            }
        }
        if (!handleRedirect(intent)) {
            if (lichess.token == null) screen = Screen.Login() else load()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleRedirect(intent)
    }

    override fun onDestroy() {
        session++
        network.shutdown()
        super.onDestroy()
    }

    private fun login() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, lichess.authorizationUri()))
        } catch (e: ActivityNotFoundException) {
            screen = Screen.Login("Aucun navigateur trouvé sur cet appareil.")
        }
    }

    private fun handleRedirect(intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (!uri.toString().startsWith(REDIRECT)) return false
        intent.data = null
        screen = Screen.Loading
        network.execute {
            val result = runCatching { lichess.finishLogin(uri) }
            runOnUiThread {
                result.onSuccess { load() }
                    .onFailure { screen = Screen.Login("La connexion n'a pas abouti : ${it.message}") }
            }
        }
        return true
    }

    private fun load() {
        screen = Screen.Loading
        games = games.copy(synced = false)
        network.execute {
            val result = runCatching { lichess.loadHome() }
            runOnUiThread {
                result.onSuccess { screen = Screen.Ready(it) }.onFailure {
                    if (it is HttpError && it.code == 401) logout()
                    else screen = Screen.Failed("Impossible de lire Lichess : ${it.message}")
                }
            }
        }
    }

    private fun syncGames(force: Boolean) {
        val userId = (screen as? Screen.Ready)?.home?.userId ?: return
        if (games.syncing || (games.synced && !force)) return
        val current = session
        games = games.copy(syncing = true, received = 0, error = null)
        fun show(change: GamesState.() -> GamesState) = runOnUiThread {
            if (current == session) games = games.change()
        }
        network.execute {
            val result = runCatching {
                val cache = store.load(userId)
                show { copy(games = cache.games, lastSync = cache.lastSync) }
                // Sans demande explicite, la copie locale suffit
                if (!force && cache.lastSync != null) return@runCatching cache.games to cache.lastSync
                show { copy(online = true) }
                val start = System.currentTimeMillis()
                val all = lichess.syncGames(
                    userId, cache.games, cache.lastSync == null, { current != session }
                ) { n -> show { copy(received = n) } }
                if (current == session) store.save(userId, all, start)
                all to start
            }
            runOnUiThread {
                if (current != session) return@runOnUiThread
                result.onSuccess { (all, date) ->
                    games = GamesState(games = all, synced = true, lastSync = date)
                }.onFailure {
                    if (it is HttpError && it.code == 401) logout()
                    else games = games.copy(
                        syncing = false,
                        online = false,
                        synced = true,
                        error = if (it is HttpError && it.code == 429)
                            "Lichess demande de patienter une minute avant de réessayer."
                        else "Lecture des parties interrompue : ${it.message}"
                    )
                }
            }
        }
    }

    private fun openGame(game: Game) {
        val side = if (game.white) "white" else "black"
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://lichess.org/${game.id}/$side")))
        } catch (e: ActivityNotFoundException) {
            games = games.copy(error = "Aucun navigateur trouvé sur cet appareil.")
        }
    }

    private fun logout() {
        session++
        games = GamesState()
        screen = Screen.Login()
        network.execute {
            store.clear()
            lichess.logout()
        }
    }
}
