package io.github.xavierro.helloclaude

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color as AndroidColor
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

class MainActivity : ComponentActivity() {
    private lateinit var lichess: Lichess
    private var screen by mutableStateOf<Screen>(Screen.Loading)
    private val network = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        lichess = Lichess(applicationContext)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Navy, background = Background)) {
                App(
                    screen = screen,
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

    private fun logout() {
        screen = Screen.Login()
        network.execute { lichess.logout() }
    }
}
