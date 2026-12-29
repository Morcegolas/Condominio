package pt.condominio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import pt.condominio.app.data.EmailSender
import pt.condominio.app.data.model.Reading
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.formatLong
import pt.condominio.app.domain.formatShort
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.EmptyState
import pt.condominio.app.ui.theme.tabular

/** Todas as leituras do contador, com reenvio e remoção. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingsScreen(vm: CondominioViewModel, onBack: () -> Unit) {
    val readings by vm.readings.collectAsState()
    val context = LocalContext.current
    var deleteTarget by remember { mutableStateOf<Reading?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Leituras do contador") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        if (readings.isEmpty()) {
            EmptyState(
                title = "Ainda não há leituras registadas",
                body = "Usa \"Registar leitura\" no painel da luz.",
                icon = Icons.Default.Email,
                modifier = Modifier.padding(padding),
            )
        } else {
            LazyColumn(
                Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(readings, key = { it.id }) { reading ->
                    ReadingCard(
                        reading = reading,
                        onResend = {
                            if (EmailSender.send(context, reading)) {
                                vm.markReadingSent(reading)
                                vm.notify("Email preparado.")
                            } else {
                                vm.notify("Não encontrei uma app de email.")
                            }
                        },
                        onDelete = { deleteTarget = reading },
                    )
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Apagar leitura") },
            text = {
                Text(
                    "${formatKwh(target.kwh)} de ${target.date.formatLong()}?\n\n" +
                        "A fotografia também será apagada.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteReading(target)
                        deleteTarget = null
                    },
                ) { Text("Apagar") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun ReadingCard(reading: Reading, onResend: () -> Unit, onDelete: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            reading.photoPath?.let { path ->
                AsyncImage(
                    model = File(path),
                    contentDescription = "Fotografia do contador",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    formatKwh(reading.kwh),
                    style = MaterialTheme.typography.titleSmall.tabular,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Default.Email,
                        contentDescription = null,
                        tint = if (reading.sent) scheme.primary else scheme.tertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        reading.date.formatShort() +
                            if (reading.sent) " · enviado" else " · por enviar",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onResend) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Reenviar email",
                    tint = scheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Apagar leitura",
                    tint = scheme.error,
                )
            }
        }
    }
}
