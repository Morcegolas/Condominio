package pt.condominio.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import pt.condominio.app.ui.AppNav
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.BiometricGate
import pt.condominio.app.ui.theme.CondominioTheme

/**
 * Regista que a app acabou de abrir outro ecrã (câmara, contactos, ficheiros,
 * app de email, escolher imagem…). Voltar desse ecrã em pouco tempo não é
 * "sair da app": o bloqueio biométrico não deve trancar nem perder o que
 * estava a ser preenchido.
 */
object ExternalActivityTracker {
    /** Há um ecrã externo aberto por nós que ainda não regressou. */
    @Volatile var awaitingReturn: Boolean = false
        private set

    @Volatile private var startedAt: Long = 0L

    /** Tolerância para voltar de um ecrã externo sem trancar a app. */
    const val GRACE_MS = 2 * 60 * 1000L

    fun onLaunch() {
        awaitingReturn = true
        startedAt = System.currentTimeMillis()
    }

    fun onFailedLaunch() {
        awaitingReturn = false
    }

    /** Voltou de um ecrã externo aberto por nós, dentro do período de tolerância. */
    fun withinGrace(): Boolean =
        awaitingReturn && System.currentTimeMillis() - startedAt <= GRACE_MS

    fun clear() {
        awaitingReturn = false
    }
}

class MainActivity : FragmentActivity() {

    private val vm: CondominioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            CondominioTheme {
                val settings by vm.settings.collectAsState()
                RequestNotificationPermission(vm)
                BiometricGate(enabled = settings.biometricLock) {
                    AppNav(vm)
                }
            }
        }
    }

    /** Todos os ecrãs externos lançados pela app passam por aqui (inclui câmara e pickers). */
    @Suppress("DEPRECATION")
    override fun startActivityForResult(intent: Intent, requestCode: Int, options: Bundle?) {
        ExternalActivityTracker.onLaunch()
        try {
            super.startActivityForResult(intent, requestCode, options)
        } catch (e: RuntimeException) {
            ExternalActivityTracker.onFailedLaunch()
            throw e
        }
    }

    override fun onResume() {
        super.onResume()
        // Se havia um ecrã externo aberto, já regressámos.
        ExternalActivityTracker.clear()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND || intent?.action == Intent.ACTION_SEND_MULTIPLE) {
            vm.handleSharedIntent(intent)
        }
    }
}

@Composable
private fun RequestNotificationPermission(vm: CondominioViewModel) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@LaunchedEffect
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) return@LaunchedEffect
        // Pede uma única vez por instalação; depois, só pelas definições do sistema.
        if (vm.currentSettings().notificationPermissionAsked) return@LaunchedEffect
        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        vm.updateSettings { it.copy(notificationPermissionAsked = true) }
    }
}
