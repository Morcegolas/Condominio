package pt.condominio.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.formatCents
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.extrasSummary
import pt.condominio.app.domain.formatLong
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.rangeLabel
import pt.condominio.app.domain.ymLabel
import pt.condominio.app.domain.ymMonth
import pt.condominio.app.domain.ymYear
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.AttachmentPreview
import pt.condominio.app.ui.components.EmptyState
import pt.condominio.app.ui.components.MonthDetailDialog
import pt.condominio.app.ui.components.PendingDot
import pt.condominio.app.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    vm: CondominioViewModel,
    paymentId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val payments by vm.payments.collectAsState()
    val payment = remember(payments, paymentId) { payments.firstOrNull { it.id == paymentId } }
    var selectedMonth by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Pagamento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        val current = payment
        if (current == null) {
            EmptyState("Pagamento não encontrado.", Icons.Default.Search, Modifier.padding(padding))
        } else {
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatCents(current.amountCents),
                        style = MaterialTheme.typography.headlineMedium.tabular,
                        modifier = Modifier.weight(1f),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (current.paid) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        } else {
                            PendingDot()
                        }
                        Text(
                            if (current.paid) "Pago" else "Por pagar",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (current.paid) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.tertiary
                            },
                        )
                    }
                }

                Text(
                    current.date.formatLong(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val count = monthsBetween(current.monthFrom, current.monthTo).size
                Text(
                    "${rangeLabel(current.monthFrom, current.monthTo)} · $count ${if (count == 1) "mês" else "meses"}",
                    style = MaterialTheme.typography.bodyMedium,
                )

                if (current.kwh != null) {
                    Text(
                        "Leitura do contador: ${formatKwh(current.kwh)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                if (count > 0) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        monthsBetween(current.monthFrom, current.monthTo).forEach { m ->
                            AssistChip(
                                onClick = { selectedMonth = m },
                                label = { Text(m.ymLabel()) },
                            )
                        }
                    }
                }

                current.extrasSummary()?.let { extras ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Extras", style = MaterialTheme.typography.labelLarge)
                        Text(extras, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                current.attachmentPath?.let { path ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Comprovativo", style = MaterialTheme.typography.labelLarge)
                        AttachmentPreview(path)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Button(onClick = { onEdit(current.id) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Edit, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Editar")
                }
            }
        }
    }

    selectedMonth?.let { m ->
        MonthDetailDialog(
            year = m.ymYear(),
            month = m.ymMonth(),
            payments = payments.filter { it.kind == payment?.kind },
            onDismiss = { selectedMonth = null },
        )
    }
}
