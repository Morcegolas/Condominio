package pt.condominio.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.Payment
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.formatCents
import pt.condominio.app.domain.extrasSummary
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.formatShort
import pt.condominio.app.domain.monthName
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.rangeLabel
import pt.condominio.app.domain.ym
import pt.condominio.app.domain.ymMonth
import pt.condominio.app.domain.ymYear
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.EmptyState
import pt.condominio.app.ui.components.KindSelector
import pt.condominio.app.ui.components.PendingDot
import pt.condominio.app.ui.components.YearHeader
import pt.condominio.app.ui.theme.tabular
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    vm: CondominioViewModel,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onRegisterMonth: (Int) -> Unit,
) {
    val payments by vm.payments.collectAsState()
    val settings by vm.settings.collectAsState()
    val year by vm.selectedYear.collectAsState()
    val selectedKind by vm.selectedKind.collectAsState()
    val luzEnabled = settings.luzGaragemEnabled
    val kind = if (luzEnabled) selectedKind else KIND_CONDOMINIO
    val list = remember(payments, year, kind) {
        payments.filter { it.kind == kind && it.date.year == year }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf(0) }
    val shown = remember(list, query, status) {
        list.filter { payment ->
            val matchesStatus = when (status) {
                1 -> payment.paid
                2 -> !payment.paid
                else -> true
            }
            val text = buildString {
                append(payment.date.formatShort())
                append(' ')
                append(formatCents(payment.amountCents))
                append(' ')
                append(rangeLabel(payment.monthFrom, payment.monthTo))
                append(' ')
                append(payment.note)
                append(' ')
                append(payment.extrasSummary().orEmpty())
                if (payment.kwh != null) {
                    append(' ')
                    append(formatKwh(payment.kwh))
                }
            }
            matchesStatus && (query.isBlank() || text.contains(query, ignoreCase = true))
        }
    }
    val total = shown.filter { it.paid }.sumOf { it.amountCents }

    // No filtro "Por pagar" do condomínio, os meses já fechados sem qualquer
    // pagamento registado aparecem também, para se poderem registar.
    val today = remember { LocalDate.now() }
    val closed = when {
        year < today.year -> 12
        year > today.year -> 0
        else -> today.monthValue - 1
    }
    val missingMonths = remember(list, year, kind, status, closed) {
        if (status == 2 && kind == KIND_CONDOMINIO && closed > 0) {
            val covered = HashSet<Int>()
            list.forEach { p -> covered.addAll(monthsBetween(p.monthFrom, p.monthTo)) }
            (1..closed).map { ym(year, it) }.filter { it !in covered }.sortedDescending()
        } else {
            emptyList()
        }
    }
    val shownMissing = remember(missingMonths, query) {
        if (query.isBlank()) {
            missingMonths
        } else {
            missingMonths.filter { m ->
                "${monthName(m.ymMonth())} ${m.ymYear()}".contains(query, ignoreCase = true)
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (luzEnabled) {
                    KindSelector(selected = kind, onSelect = vm::setSelectedKind)
                }
                YearHeader(year, onChange = vm::setSelectedYear)
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Pesquisar por mês, nota, valor…") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Limpar")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Todos" to 0, "Pago" to 1, "Por pagar" to 2).forEach { (label, value) ->
                        FilterChip(
                            selected = status == value,
                            onClick = { status = value },
                            label = { Text(label) },
                        )
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Total pago em $year",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            )
                            Text(
                                formatCents(total),
                                style = MaterialTheme.typography.headlineSmall.tabular,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                        Text(
                            "${shown.size} registos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (shown.isEmpty() && shownMissing.isEmpty()) {
                if (list.isEmpty()) {
                    EmptyState(
                        title = "Sem pagamentos em $year",
                        body = "Usa o botão + para registar o primeiro.",
                        icon = Icons.Default.List,
                    )
                } else {
                    EmptyState(
                        title = "Sem resultados",
                        body = "Nada corresponde à pesquisa atual.",
                        icon = Icons.Default.Search,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(shownMissing, key = { "m$it" }) { month ->
                        MissingMonthCard(month, onClick = { onRegisterMonth(month) })
                    }
                    items(shown, key = { "p${it.id}" }) { payment ->
                        PaymentCard(payment, onClick = { onOpen(payment.id) })
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onNew,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Novo pagamento")
        }
    }
}

/** Mês fechado sem qualquer pagamento registado: tocar abre o formulário. */
@Composable
private fun MissingMonthCard(month: Int, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = scheme.tertiaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    PendingDot(color = scheme.tertiary)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "${monthName(month.ymMonth())} ${month.ymYear()}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "Sem pagamento registado",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
            Text(
                "Registar",
                style = MaterialTheme.typography.labelLarge,
                color = scheme.primary,
                modifier = Modifier.padding(end = 4.dp),
            )
        }
    }
}

@Composable
fun PaymentCard(payment: Payment, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        border = BorderStroke(1.dp, scheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (payment.paid) {
                    scheme.primaryContainer
                } else {
                    scheme.tertiaryContainer.copy(alpha = 0.5f)
                },
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (payment.paid) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        PendingDot(color = scheme.tertiary)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(payment.date.formatShort(), style = MaterialTheme.typography.titleSmall)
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
                        extras,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.tertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(4.dp))
            Text(
                formatCents(payment.amountCents),
                style = MaterialTheme.typography.titleMedium.tabular,
            )
        }
    }
}
