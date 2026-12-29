package pt.condominio.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.condominio.app.data.model.Payment
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.formatCents
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.formatShort
import pt.condominio.app.domain.extrasSummary
import pt.condominio.app.domain.monthName
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.rangeLabel
import pt.condominio.app.domain.ym
import pt.condominio.app.ui.theme.tabular

/**
 * Detalhe de um mês: pagamentos que o cobrem, valores e extras (notas).
 */
@Composable
fun MonthDetailDialog(
    year: Int,
    month: Int,
    payments: List<Payment>,
    onDismiss: () -> Unit,
    onOpenPayment: ((Long) -> Unit)? = null,
) {
    val target = ym(year, month)
    val covering = remember(payments, target) {
        payments
            .filter { monthsBetween(it.monthFrom, it.monthTo).contains(target) }
            .sortedBy { it.dateEpochDay }
    }
    val paidCount = covering.count { it.paid }
    val scheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("${monthName(month)} $year", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val status: @Composable () -> Unit = {
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when {
                            covering.isEmpty() || paidCount == 0 -> PendingDot()
                            paidCount == 1 -> Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.padding(4.dp).size(18.dp),
                                tint = scheme.primary,
                            )
                            else -> Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.padding(4.dp).size(18.dp),
                                tint = scheme.error,
                            )
                        }
                        val label = when {
                            covering.isEmpty() -> "Sem pagamentos registados"
                            paidCount == 0 -> "Por pagar"
                            paidCount == 1 -> "Pago"
                            else -> "$paidCount pagamentos cobrem este mês"
                        }
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                paidCount > 1 -> scheme.error
                                else -> scheme.onSurfaceVariant
                            },
                        )
                    }
                }
                status()

                if (covering.isNotEmpty()) {
                    Column(
                        Modifier
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        covering.forEach { payment ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = scheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (onOpenPayment != null) {
                                            Modifier.clickable {
                                                onDismiss()
                                                onOpenPayment(payment.id)
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ),
                            ) {
                                Column(
                                    Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (payment.paid) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = scheme.primary,
                                                modifier = Modifier.padding(4.dp).size(16.dp),
                                            )
                                        } else {
                                            Box(Modifier.padding(9.dp)) { PendingDot() }
                                        }
                                        Text(
                                            formatCents(payment.amountCents),
                                            style = MaterialTheme.typography.titleMedium.tabular,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            payment.date.formatShort(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        rangeLabel(payment.monthFrom, payment.monthTo),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                    if (payment.kwh != null) {
                                        Text(
                                            "Leitura: ${formatKwh(payment.kwh)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    payment.extrasSummary()?.let { extras ->
                                        Text(
                                            "Extras: $extras",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.tertiary,
                                        )
                                    }
                                }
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
