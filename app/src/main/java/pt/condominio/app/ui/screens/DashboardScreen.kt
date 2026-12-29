package pt.condominio.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import pt.condominio.app.R
import pt.condominio.app.data.EmailSender
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.data.model.Reading
import pt.condominio.app.data.model.date
import pt.condominio.app.domain.MonthCoverage
import pt.condominio.app.domain.coverageForYear
import pt.condominio.app.domain.formatCents
import pt.condominio.app.domain.formatKwh
import pt.condominio.app.domain.formatShort
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.rangeLabel
import pt.condominio.app.domain.ymMonth
import pt.condominio.app.domain.ymYear
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.CoverageGrid
import pt.condominio.app.ui.components.CoverageProgress
import pt.condominio.app.ui.components.KindSelector
import pt.condominio.app.ui.components.MonthDetailDialog
import pt.condominio.app.ui.components.PendingDot
import pt.condominio.app.ui.components.StatusLine
import pt.condominio.app.ui.components.YearHeader
import pt.condominio.app.ui.components.rememberIsExpandedWidth
import pt.condominio.app.ui.theme.tabular

@Composable
fun DashboardScreen(
    vm: CondominioViewModel,
    onNewPayment: () -> Unit,
    onNewPending: () -> Unit,
    onOpenPayment: (Long) -> Unit,
    onNewReading: () -> Unit,
    onOpenReadings: () -> Unit,
) {
    val payments by vm.payments.collectAsState()
    val readings by vm.readings.collectAsState()
    val settings by vm.settings.collectAsState()
    val year by vm.selectedYear.collectAsState()
    val selectedKind by vm.selectedKind.collectAsState()
    val luzEnabled = settings.luzGaragemEnabled
    val kind = if (luzEnabled) selectedKind else KIND_CONDOMINIO
    var selectedMonth by remember { mutableStateOf<Int?>(null) }
    var markPaidTarget by remember { mutableStateOf<Payment?>(null) }
    val context = LocalContext.current
    val expanded = rememberIsExpandedWidth()

    val ofKind = remember(payments, kind) { payments.filter { it.kind == kind } }
    val pending = remember(ofKind) { ofKind.filter { !it.paid }.sortedBy { it.dateEpochDay } }
    val yearPayments = remember(ofKind, year) { ofKind.filter { it.date.year == year } }
    val totalPaid = yearPayments.filter { it.paid }.sumOf { it.amountCents }
    val paidCount = yearPayments.count { it.paid }
    val coverage = remember(ofKind, year) { coverageForYear(ofKind, year) }

    // Meses do ano com "extras" (pagamentos já pagos com nota preenchida).
    val monthsWithExtras = remember(ofKind, year) {
        ofKind.asSequence()
            .filter { it.paid && it.note.isNotBlank() }
            .flatMap { monthsBetween(it.monthFrom, it.monthTo).asSequence() }
            .filter { it.ymYear() == year }
            .map { it.ymMonth() }
            .toSet()
    }

    // Meses já decorridos no ano selecionado: 12 para anos passados, 0 para
    // anos futuros. Os meses futuros não contam como "por pagar".
    val today = remember { LocalDate.now() }
    val elapsed = when {
        year < today.year -> 12
        year > today.year -> 0
        else -> today.monthValue
    }
    // Meses já fechados (até ao mês anterior): o mês corrente ainda não conta
    // como "por pagar". A barra da "Cobertura dos 12 meses" mantém-se pelos
    // meses decorridos (inclui o corrente).
    val closed = when {
        year < today.year -> 12
        year > today.year -> 0
        else -> today.monthValue - 1
    }
    val uncovered = if (closed == 0) 0 else coverage.take(closed).count { it.count == 0 }
    val duplicates = coverage.count { it.count > 1 }
    val covered = if (elapsed == 0) 0 else coverage.take(elapsed).count { it.count > 0 }
    // Título: o nome do condomínio nos dois painéis. Subtítulo: a fração no
    // condomínio; "Garagem 16" (a partir do Número de Garagem) na luz.
    val title = settings.condominio.ifBlank {
        if (kind == KIND_LUZ) "Luz da garagem" else "Condomínio"
    }
    val subtitle = if (kind == KIND_LUZ) {
        val numero = settings.numeroGaragem.trim()
        when {
            numero.isEmpty() -> ""
            numero.startsWith("garagem", ignoreCase = true) -> numero
            else -> "Garagem $numero"
        }
    } else {
        settings.fracao
    }

    val showReadings = kind == KIND_LUZ
    val showPending = kind == KIND_CONDOMINIO && pending.isNotEmpty()
    val hasSide = showReadings || showPending

    val resend: (Reading) -> Unit = { reading ->
        if (EmailSender.send(context, reading)) {
            vm.markReadingSent(reading)
        } else {
            vm.notify("Não encontrei uma app de email.")
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (luzEnabled) {
                KindSelector(selected = kind, onSelect = vm::setSelectedKind)
            }

            YearHeader(year, onChange = vm::setSelectedYear)

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    "Pago em $year",
                    formatCents(totalPaid),
                    Modifier.weight(1f),
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
                StatCard(
                    "Pagamentos",
                    "$paidCount",
                    Modifier.weight(1f),
                    MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }

            // Em ecrãs largos (tablets/landscape), a cobertura ocupa a coluna
            // principal e as leituras / pendentes ficam ao lado.
            if (expanded) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(
                        Modifier.weight(if (hasSide) 1.15f else 1f),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CoveragePanel(
                            year = year,
                            kind = kind,
                            covered = covered,
                            elapsed = elapsed,
                            uncovered = uncovered,
                            duplicates = duplicates,
                            duplicateWarningEnabled = settings.duplicateWarningEnabled,
                            coverage = coverage,
                            monthsWithExtras = monthsWithExtras,
                            onMonthClick = { selectedMonth = it },
                            onNewPending = onNewPending,
                        )
                    }
                    if (hasSide) {
                        Column(
                            Modifier.weight(0.85f),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (showReadings) {
                                ReadingsPanel(
                                    readings = readings,
                                    onResend = resend,
                                    onOpenReadings = onOpenReadings,
                                )
                            }
                            if (showPending) {
                                PendingPanel(
                                    pending = pending,
                                    onMarkPaid = { markPaidTarget = it },
                                )
                            }
                        }
                    }
                }
            } else {
                if (showReadings) {
                    ReadingsPanel(
                        readings = readings,
                        onResend = resend,
                        onOpenReadings = onOpenReadings,
                    )
                }
                CoveragePanel(
                    year = year,
                    kind = kind,
                    covered = covered,
                    elapsed = elapsed,
                    uncovered = uncovered,
                    duplicates = duplicates,
                    duplicateWarningEnabled = settings.duplicateWarningEnabled,
                    coverage = coverage,
                    monthsWithExtras = monthsWithExtras,
                    onMonthClick = { selectedMonth = it },
                    onNewPending = onNewPending,
                )
                if (showPending) {
                    PendingPanel(
                        pending = pending,
                        onMarkPaid = { markPaidTarget = it },
                    )
                }
            }

            Spacer(Modifier.height(112.dp))
        }

        if (kind == KIND_LUZ) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExtendedFloatingActionButton(
                    onClick = onNewReading,
                    icon = {
                        Icon(painterResource(R.drawable.ic_bulb), contentDescription = null)
                    },
                    text = {
                        Text(
                            "Registar leitura",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    },
                )
                ExtendedFloatingActionButton(
                    onClick = onNewPayment,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = {
                        Text(
                            "Registar pagamento",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    },
                )
            }
        } else {
            ExtendedFloatingActionButton(
                onClick = onNewPayment,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Registar pagamento") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
            )
        }
    }

    selectedMonth?.let { month ->
        MonthDetailDialog(
            year = year,
            month = month,
            payments = ofKind,
            onDismiss = { selectedMonth = null },
            onOpenPayment = onOpenPayment,
        )
    }

    markPaidTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { markPaidTarget = null },
            title = { Text("Marcar como pago") },
            text = {
                Text(
                    "${formatCents(target.amountCents)} · ${rangeLabel(target.monthFrom, target.monthTo)}\n\n" +
                        "Marcar como pago? A data de registo não muda.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.markPaid(target)
                        markPaidTarget = null
                    },
                ) { Text("Marcar pago") }
            },
            dismissButton = {
                TextButton(onClick = { markPaidTarget = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    container: Color = MaterialTheme.colorScheme.primaryContainer,
    content: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(Modifier.padding(18.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = content.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall.tabular)
        }
    }
}

@Composable
private fun CoveragePanel(
    year: Int,
    kind: Int,
    covered: Int,
    elapsed: Int,
    uncovered: Int,
    duplicates: Int,
    duplicateWarningEnabled: Boolean,
    coverage: List<MonthCoverage>,
    monthsWithExtras: Set<Int>,
    onMonthClick: (Int) -> Unit,
    onNewPending: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Cobertura dos 12 meses",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (kind == KIND_CONDOMINIO) {
                    TextButton(onClick = onNewPending) { Text("+ Valor a pagar") }
                }
            }
            if (elapsed > 0) {
                CoverageProgress(covered, elapsed)
            }
            CoverageGrid(
                coverage,
                dimAfter = elapsed,
                monthsWithExtras = monthsWithExtras,
                onMonthClick = onMonthClick,
            )
            if (monthsWithExtras.isNotEmpty()) {
                // Mesmo tamanho/estrutura da StatusLine ("Todos os meses cobertos").
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .background(scheme.tertiary, CircleShape),
                        )
                    }
                    Text("Mês com extras", style = MaterialTheme.typography.bodyMedium)
                }
            }

            when {
                elapsed == 0 -> {
                    StatusLine("Ainda não chegámos a $year.") {
                        Icon(
                            Icons.Filled.DateRange,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = scheme.onSurfaceVariant,
                        )
                    }
                    if (duplicates > 0 && duplicateWarningEnabled) {
                        StatusLine(
                            "$duplicates ${if (duplicates == 1) "mês duplicado" else "meses duplicados"}.",
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = scheme.error,
                            )
                        }
                    }
                }

                uncovered == 0 && (duplicates == 0 || !duplicateWarningEnabled) ->
                    StatusLine(
                        if (elapsed == 12) "Todos os meses cobertos." else "Em dia até agora.",
                    ) {
                        Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = scheme.primary,
                        )
                    }

                else -> {
                    if (uncovered > 0) {
                        StatusLine(
                            "$uncovered ${if (uncovered == 1) "mês por pagar" else "meses por pagar"}.",
                        ) {
                            PendingDot()
                        }
                    }
                    if (duplicates > 0 && duplicateWarningEnabled) {
                        StatusLine(
                            "$duplicates ${if (duplicates == 1) "mês duplicado" else "meses duplicados"}.",
                        ) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = scheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingsPanel(
    readings: List<Reading>,
    onResend: (Reading) -> Unit,
    onOpenReadings: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Leituras do contador",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (readings.isNotEmpty()) {
                    TextButton(onClick = onOpenReadings) { Text("Ver todas") }
                }
            }
            if (readings.isEmpty()) {
                Text(
                    "Sem leituras registadas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            } else {
                readings.take(4).forEach { reading ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            Icons.Filled.Email,
                            contentDescription = null,
                            tint = if (reading.sent) scheme.primary else scheme.tertiary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                formatKwh(reading.kwh),
                                style = MaterialTheme.typography.titleSmall.tabular,
                            )
                            Text(
                                reading.date.formatShort() +
                                    if (reading.sent) " · enviado" else " · por enviar",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onResend(reading) }) {
                            Icon(
                                Icons.Filled.Send,
                                contentDescription = "Reenviar email",
                                tint = scheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingPanel(
    pending: List<Payment>,
    onMarkPaid: (Payment) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        colors = CardDefaults.cardColors(containerColor = scheme.tertiaryContainer),
        modifier = Modifier.animateContentSize(),
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Por pagar",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onTertiaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatCents(pending.sumOf { it.amountCents }),
                    style = MaterialTheme.typography.titleMedium.tabular,
                    color = scheme.onTertiaryContainer,
                )
            }
            pending.take(5).forEach { p ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            formatCents(p.amountCents),
                            style = MaterialTheme.typography.titleSmall.tabular,
                            color = scheme.onTertiaryContainer,
                        )
                        Text(
                            "${rangeLabel(p.monthFrom, p.monthTo)} · ${p.date.formatShort()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onTertiaryContainer.copy(alpha = 0.8f),
                        )
                    }
                    TextButton(
                        onClick = { onMarkPaid(p) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = scheme.onTertiaryContainer,
                        ),
                    ) { Text("Marcar pago") }
                }
            }
        }
    }
}
