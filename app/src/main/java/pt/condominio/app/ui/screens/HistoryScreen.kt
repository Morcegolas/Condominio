package pt.condominio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.ExtrasCalculator
import pt.condominio.app.domain.formatCents
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.EmptyState
import pt.condominio.app.ui.components.KindSelector
import pt.condominio.app.ui.theme.tabular

@Composable
fun HistoryScreen(vm: CondominioViewModel, onOpenYear: (Int) -> Unit) {
    val payments by vm.payments.collectAsState()
    val settings by vm.settings.collectAsState()
    val selectedKind by vm.selectedKind.collectAsState()
    val luzEnabled = settings.luzGaragemEnabled
    val kind = if (luzEnabled) selectedKind else KIND_CONDOMINIO
    val ofKind = remember(payments, kind) { payments.filter { it.kind == kind } }
    val byYear = remember(ofKind) {
        ofKind.groupBy { it.date.year }.toSortedMap(compareByDescending { it })
    }
    val grandTotal = ofKind.filter { it.paid }.sumOf { it.amountCents }
    val extrasByYear = remember(ofKind) { ExtrasCalculator.extrasByYear(ofKind) }
    val topExpensesByYear = remember(ofKind) { ExtrasCalculator.topExpensesByYear(ofKind) }
    val grandExtras = extrasByYear.values.sum()

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Histórico", style = MaterialTheme.typography.headlineSmall)
        if (luzEnabled) {
            KindSelector(selected = kind, onSelect = vm::setSelectedKind)
        }

        if (byYear.isEmpty()) {
            EmptyState(
                title = "Ainda não há pagamentos registados",
                body = "Os totais por ano aparecem aqui.",
                icon = Icons.Default.DateRange,
            )
        } else {
            LazyColumn(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(byYear.entries.toList(), key = { it.key }) { entry ->
                    val year = entry.key
                    val paidInYear = entry.value.filter { it.paid }
                    val yearExtras = extrasByYear[year] ?: 0L
                    val topExtras = topExpensesByYear[year].orEmpty()
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenYear(year) },
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "$year",
                                        style = MaterialTheme.typography.labelMedium.tabular,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    formatCents(paidInYear.sumOf { it.amountCents }),
                                    style = MaterialTheme.typography.titleMedium.tabular,
                                )
                                Text(
                                    "${paidInYear.size} pagamentos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (yearExtras > 0) {
                                    Text(
                                        "Extras: ${formatCents(yearExtras)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.tertiary,
                                    )
                                    topExtras.forEach { expense ->
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(top = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                "•",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                            Text(
                                                expense.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                formatCents(expense.amountCents),
                                                style = MaterialTheme.typography.bodySmall.tabular,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                    }
                                }
                            }
                            Icon(
                                Icons.Default.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(
                    Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Total",
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            formatCents(grandTotal),
                            style = MaterialTheme.typography.titleMedium.tabular,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    if (grandExtras > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Extras no total",
                                Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                            Text(
                                formatCents(grandExtras),
                                style = MaterialTheme.typography.bodyMedium.tabular,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}
