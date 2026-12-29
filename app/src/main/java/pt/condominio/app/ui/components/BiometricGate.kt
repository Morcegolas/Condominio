package pt.condominio.app.ui.components

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import pt.condominio.app.ExternalActivityTracker

private fun Context.findFragmentActivity(): FragmentActivity? {
    var context: Context? = this
    while (context != null) {
        if (context is FragmentActivity) return context
        context = (context as? ContextWrapper)?.baseContext
    }
    return null
}

/**
 * Pede biometria (ou código do telemóvel) antes de mostrar o conteúdo, quando
 * ativado. Se o telemóvel não tiver autenticação configurada, deixa entrar
 * para não bloquear a app. O pedido é automático ao (re)abrir a app; depois
 * de um cancelamento, só volta a pedir quando o utilizador tocar no botão
 * (evita ciclos de pedidos, nomeadamente com o código do telemóvel).
 *
 * O ecrã de bloqueio é uma camada por cima do conteúdo (que nunca é
 * desmontado): um ecrã aberto pela app (câmara, contactos, ficheiros) não
 * tranca a app ao regressar, e mesmo quando tranca nada do que estava a ser
 * preenchido se perde.
 */
@Composable
fun BiometricGate(enabled: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val canAuthenticate = remember(context) {
        BiometricManager.from(context).canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
        ) == BiometricManager.BIOMETRIC_SUCCESS
    }
    var unlocked by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }
    // AutoArmed: se o pedido é para sair automaticamente na próxima abertura.
    // PromptActive: se há um pedido a mostrar neste momento.
    var autoArmed by remember { mutableStateOf(true) }
    var promptActive by remember { mutableStateOf(false) }

    val active = enabled && canAuthenticate && activity != null

    if (active) {
        // Tranca quando a app sai do ecrã (ON_STOP) e volta a pedir a biometria
        // automaticamente quando regressa (ON_START).
        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> {
                        val returningFromOwnLaunch = ExternalActivityTracker.withinGrace()
                        if (unlocked && !returningFromOwnLaunch) {
                            // Regresso de um ecrã externo depois do período de
                            // tolerância: tranca e pede biometria.
                            unlocked = false
                            autoArmed = true
                        }
                        if (!unlocked && autoArmed) attempt++
                    }

                    Lifecycle.Event.ON_STOP -> {
                        // Se fomos nós a abrir outro ecrã (câmara, contactos,
                        // ficheiros, email), não trancar agora: a decisão é
                        // tomada no ON_START, consoante o tempo de ausência.
                        if (!ExternalActivityTracker.awaitingReturn) {
                            unlocked = false
                            if (!promptActive) autoArmed = true
                        }
                    }

                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        if (!unlocked) {
            LaunchedEffect(attempt) {
                val prompt = BiometricPrompt(
                    activity!!,
                    ContextCompat.getMainExecutor(context),
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            error = null
                            promptActive = false
                            autoArmed = true
                            unlocked = true
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                            error = errString.toString()
                            promptActive = false
                            // Cancelou: daqui para a frente, só quando tocar no botão.
                            autoArmed = false
                        }
                    },
                )
                promptActive = true
                prompt.authenticate(
                    BiometricPrompt.PromptInfo.Builder()
                        .setTitle("Condominio")
                        .setSubtitle("Desbloquear para ver os pagamentos")
                        .setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK or
                                BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                        )
                        .build(),
                )
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // O conteúdo fica sempre composto: a navegação, o formulário e o que
        // estava preenchido sobrevivem a qualquer bloqueio.
        content()

        if (active && !unlocked) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    // Absorve todos os toques para o conteúdo por baixo não os receber.
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    ) {
                        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(34.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Bloqueado", style = MaterialTheme.typography.titleLarge)
                    Text(
                        error ?: "Usa a biometria ou o código do telemóvel para entrar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = { attempt++ }) { Text("Desbloquear") }
                }
            }
        }
    }
}
