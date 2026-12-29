package pt.condominio.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.condominio.app.BuildConfig
import pt.condominio.app.domain.formatLong
import pt.condominio.app.ui.CondominioViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SettingsScreen(vm: CondominioViewModel) {
    val settings by vm.settings.collectAsState()

    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var showInstructions by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingImport = uri
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pendingRestore = uri
    }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri)
    }
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) vm.exportBackup(uri)
    }
    val excelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ),
    ) { uri ->
        if (uri != null) vm.exportExcel(uri)
    }
    val luzExcelLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        ),
    ) { uri ->
        if (uri != null) vm.exportLuzExcel(uri)
    }

    val today = LocalDate.now()
    var condominio by remember(settings.condominio) { mutableStateOf(settings.condominio) }
    var fracao by remember(settings.fracao) { mutableStateOf(settings.fracao) }
    var numeroGaragem by remember(settings.numeroGaragem) { mutableStateOf(settings.numeroGaragem) }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
        Text("Definições", style = MaterialTheme.typography.headlineSmall)

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("O meu condomínio", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = condominio,
                    onValueChange = { condominio = it },
                    label = { Text("Condomínio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = fracao,
                    onValueChange = { fracao = it },
                    label = { Text("Fração") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (settings.luzGaragemEnabled) {
                    OutlinedTextField(
                        value = numeroGaragem,
                        onValueChange = { numeroGaragem = it },
                        label = { Text("Número de Garagem") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Button(
                    onClick = {
                        vm.updateSettings {
                            it.copy(
                                condominio = condominio,
                                fracao = fracao,
                                numeroGaragem = numeroGaragem,
                            )
                        }
                        vm.notify("Definições guardadas.")
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Guardar")
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Luz da garagem", style = MaterialTheme.typography.titleMedium)
                SwitchRow(
                    title = "Mostrar Luz da garagem",
                    subtitle = "Painel, leituras e pagamentos da luz; desligar não apaga dados",
                    checked = settings.luzGaragemEnabled,
                    onCheckedChange = { value -> vm.updateSettings { it.copy(luzGaragemEnabled = value) } },
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Lembretes", style = MaterialTheme.typography.titleMedium)
                SwitchRow(
                    title = "Avisar dia 1 de cada mês",
                    subtitle = "Quando houver meses por pagar",
                    checked = settings.reminderEnabled,
                    onCheckedChange = { value -> vm.updateSettings { it.copy(reminderEnabled = value) } },
                )
                SwitchRow(
                    title = "Avisar meses duplicados",
                    subtitle = "Mostrar ⚠️ no painel",
                    checked = settings.duplicateWarningEnabled,
                    onCheckedChange = { value -> vm.updateSettings { it.copy(duplicateWarningEnabled = value) } },
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Segurança", style = MaterialTheme.typography.titleMedium)
                SwitchRow(
                    title = "Pedir biometria ao abrir",
                    subtitle = "Biometria ou código; volta a bloquear em segundo plano",
                    checked = settings.biometricLock,
                    onCheckedChange = { value -> vm.updateSettings { it.copy(biometricLock = value) } },
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Dados", style = MaterialTheme.typography.titleMedium)
                ActionRow("Importar do Excel", "Substitui os dados do tipo correspondente") {
                    importLauncher.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/octet-stream",
                        ),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ActionRow("Exportar CSV", "Para abrir no Excel") {
                    csvLauncher.launch("condominio-$today.csv")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ActionRow("Exportar para Excel", "Só pagamentos do condomínio") {
                    excelLauncher.launch("Pagamentos Condominio-$today.xlsx")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                if (settings.luzGaragemEnabled) {
                    ActionRow("Exportar Luz p/ Excel", "Só a luz da garagem (reimportável)") {
                        luzExcelLauncher.launch("Luz garagem-$today.xlsx")
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
                ActionRow("Criar backup (ZIP)", "Pagamentos + comprovativos") {
                    backupLauncher.launch("condominio-backup-$today.zip")
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ActionRow("Restaurar backup", "Substitui os dados atuais") {
                    restoreLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                }
                if (settings.lastBackupMillis > 0) {
                    Text(
                        "Último backup: ${formatTimestamp(settings.lastBackupMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }

        Card {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ActionRow("Instruções de utilização", "Guia rápido da aplicação") {
                    showInstructions = true
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Sobre", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Aplicação Condomínio ${BuildConfig.VERSION_NAME} · Offline · Android",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Desenvolvido por Morcegolas",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
            }
    }

    pendingImport?.let { uri ->
        ConfirmDialog(
            title = "Importar do Excel",
            message = "Isto substitui todos os pagamentos atuais pelos dados da folha. Continuar?",
            onConfirm = {
                vm.importExcel(uri)
                pendingImport = null
            },
            onDismiss = { pendingImport = null },
        )
    }

    pendingRestore?.let { uri ->
        ConfirmDialog(
            title = "Restaurar backup",
            message = "Isto substitui todos os pagamentos atuais pelo conteúdo do backup. Continuar?",
            onConfirm = {
                vm.restoreBackup(uri)
                pendingRestore = null
            },
            onDismiss = { pendingRestore = null },
        )
    }

    if (showInstructions) {
        InstructionsDialog(onDismiss = { showInstructions = false })
    }
}

private data class HelpSection(val title: String, val lines: List<String>)

private val HELP_SECTIONS = listOf(
    HelpSection(
        "Início",
        listOf(
            "Escolhe Condomínio ou Luz garagem e o ano.",
            "Vê o total pago, o número de pagamentos e a cobertura dos 12 meses (✓ pago, ○ por pagar, ⚠ duplicado).",
            "Toca num mês para ver os pagamentos que o cobrem.",
        ),
    ),
    HelpSection(
        "Registar pagamento",
        listOf(
            "Data, valor, estado (Pago / Por pagar), meses cobertos (De → Até, pode atravessar o ano), extras e comprovativo (imagem ou PDF; toca para abrir).",
            "«Por pagar» fica pendente no Início até tocares em «Marcar pago». A data de registo não muda.",
        ),
    ),
    HelpSection(
        "Pagamentos e Histórico",
        listOf(
            "Lista por ano com pesquisa e filtros (Pago / Por pagar).",
            "Histórico: totais por ano; toca num ano para abrir os pagamentos.",
        ),
    ),
    HelpSection(
        "Luz garagem",
        listOf(
            "Regista pagamentos e leituras do contador: fotografia, kWh lidos automaticamente da foto (editáveis) e email (podes escolher dos contactos).",
            "«Ver todas» permite reenviar ou apagar leituras.",
            "Podes desligar a Luz garagem nas Definições; os dados não são apagados.",
        ),
    ),
    HelpSection(
        "Partilhar para a app",
        listOf(
            "Partilha um email ou PDF do condomínio: a app abre o formulário com o valor e o mês preenchidos.",
        ),
    ),
    HelpSection(
        "Definições",
        listOf(
            "Nome do condomínio, fração e número de garagem.",
            "Lembretes mensais e bloqueio por biometria.",
            "Importar do Excel, exportar CSV/Excel e criar ou restaurar backup (ZIP com comprovativos e fotografias).",
        ),
    ),
)

@Composable
private fun InstructionsDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Instruções de utilização", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Guia rápido da aplicação",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                HELP_SECTIONS.forEach { section ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            section.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                        )
                        section.lines.forEach { line ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    "•",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    line,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        },
    )
}

private fun formatTimestamp(millis: Long): String =
    Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().formatLong()

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Default.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Continuar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
