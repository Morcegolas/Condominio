package pt.condominio.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pt.condominio.app.data.model.ExtraItem
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.domain.ExtrasCalculator
import pt.condominio.app.domain.centsToInput
import pt.condominio.app.domain.formatLong
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.parseAmountToCents
import pt.condominio.app.domain.rangeLabel
import pt.condominio.app.domain.toYearMonth
import pt.condominio.app.domain.toYm
import pt.condominio.app.domain.ymLongLabel
import pt.condominio.app.domain.ymLabel
import pt.condominio.app.ui.CondominioViewModel
import pt.condominio.app.ui.components.AttachmentPreview
import pt.condominio.app.ui.components.KindSelector
import pt.condominio.app.ui.components.MonthPickerDialog
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentFormScreen(
    vm: CondominioViewModel,
    paymentId: Long,
    startUnpaid: Boolean = false,
    /** Mês (AAAAMM) a pré-preencher num pagamento novo (ex.: mês sem registo). */
    prefillMonth: Int = 0,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val payments by vm.payments.collectAsState()
    val existing = remember(payments, paymentId) { payments.firstOrNull { it.id == paymentId } }
    val settings by vm.settings.collectAsState()
    val luzEnabled = settings.luzGaragemEnabled

    // rememberSaveable: o que já foi preenchido sobrevive a rodar o ecrã
    // (ou a qualquer outra mudança de configuração).
    var date by rememberSaveable(stateSaver = LocalDateSaver) { mutableStateOf(LocalDate.now()) }
    var kind by rememberSaveable { mutableIntStateOf(vm.selectedKind.value) }
    var amountText by rememberSaveable { mutableStateOf("") }
    var extras by rememberSaveable(stateSaver = ExtraDraftsSaver) { mutableStateOf(emptyList<ExtraDraft>()) }
    var paid by rememberSaveable { mutableStateOf(!startUnpaid) }
    val prefill = if (prefillMonth > 0) runCatching { prefillMonth.toYearMonth() }.getOrNull() else null
    var from by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(prefill ?: YearMonth.now()) }
    var to by rememberSaveable(stateSaver = YearMonthSaver) { mutableStateOf(prefill ?: YearMonth.now()) }
    var kwhText by rememberSaveable { mutableStateOf("") }
    var attachmentPath by rememberSaveable { mutableStateOf<String?>(null) }
    var loaded by rememberSaveable { mutableStateOf(paymentId == 0L) }
    // Módulo Luz garagem desligado: os pagamentos são sempre do condomínio.
    val effectiveKind = if (luzEnabled) kind else KIND_CONDOMINIO

    LaunchedEffect(existing) {
        val p = existing
        if (!loaded && p != null) {
            date = LocalDate.ofEpochDay(p.dateEpochDay)
            kind = p.kind
            amountText = centsToInput(p.amountCents)
            extras = (p.extras?.takeIf { it.isNotEmpty() } ?: ExtrasCalculator.itemsFor(p, payments))
                .map { ExtraDraft(it.name, centsToInput(it.amountCents)) }
            paid = p.paid
            from = p.monthFrom.toYearMonth()
            to = p.monthTo.toYearMonth()
            kwhText = p.kwh?.toString() ?: ""
            attachmentPath = p.attachmentPath
            loaded = true
        }
    }

    LaunchedEffect(Unit) {
        if (paymentId == 0L) {
            val draft = vm.sharedDraft.value
            if (draft != null) {
                draft.amountCents?.let { amountText = centsToInput(it) }
                draft.month?.let { value ->
                    from = value.toYearMonth()
                    to = value.toYearMonth()
                }
                if (draft.extras.isNotEmpty()) {
                    extras = draft.extras.map { ExtraDraft(it.name, centsToInput(it.amountCents)) }
                }
                vm.consumeSharedDraft()
            }
        }
    }

    var showDatePicker by remember { mutableStateOf(false) }
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let {
                            date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    var monthPickerFor by remember { mutableStateOf<Int?>(null) }
    val picking = monthPickerFor
    if (picking != null) {
        MonthPickerDialog(
            title = if (picking == 0) "Mês inicial" else "Mês final",
            initial = if (picking == 0) from else to,
            onDismiss = { monthPickerFor = null },
            onConfirm = { value ->
                if (picking == 0) from = value else to = value
                monthPickerFor = null
            },
        )
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = vm.saveAttachment(uri)
                if (saved != null) {
                    attachmentPath = saved
                } else {
                    vm.notify("Não foi possível guardar o comprovativo.")
                }
            }
        }
    }

    val cents = parseAmountToCents(amountText)
    // Cada linha de extras preenchida tem de ter um valor válido.
    val extrasValid = extras.all { draft ->
        when {
            draft.name.isBlank() && draft.amount.isBlank() -> true
            draft.amount.isBlank() -> false
            else -> parseAmountToCents(draft.amount) != null
        }
    }
    val canSave = cents != null && !to.isBefore(from) && extrasValid
    val monthCount = monthsBetween(from.toYm(), to.toYm()).size

    var duplicateMonths by remember { mutableStateOf<List<Int>>(emptyList()) }

    fun saveNow() {
        val value = parseAmountToCents(amountText) ?: return
        if (to.isBefore(from)) return
        val items = mutableListOf<ExtraItem>()
        for (draft in extras) {
            if (draft.name.isBlank() && draft.amount.isBlank()) continue
            val itemValue = parseAmountToCents(draft.amount) ?: return
            items += ExtraItem(draft.name.trim().ifBlank { "Outros extras" }, itemValue)
        }
        vm.save(
            Payment(
                id = existing?.id ?: 0L,
                dateEpochDay = date.toEpochDay(),
                amountCents = value,
                paid = paid,
                monthFrom = from.toYm(),
                monthTo = to.toYm(),
                note = existing?.note.orEmpty(),
                attachmentPath = attachmentPath,
                kind = effectiveKind,
                kwh = kwhText.toIntOrNull(),
                extras = items.takeIf { it.isNotEmpty() },
            ),
        ) { onBack() }
    }

    fun trySave() {
        val value = parseAmountToCents(amountText) ?: return
        if (to.isBefore(from)) return
        val target = monthsBetween(from.toYm(), to.toYm())
        val overlaps = if (target.isNotEmpty()) {
            val covered = HashSet<Int>()
            payments
                .filter { it.paid && it.kind == effectiveKind && it.id != existing?.id }
                .forEach { p -> covered.addAll(monthsBetween(p.monthFrom, p.monthTo)) }
            target.filter { it in covered }
        } else {
            emptyList()
        }
        if (overlaps.isEmpty()) saveNow() else duplicateMonths = overlaps
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(if (paymentId == 0L) "Novo pagamento" else "Editar pagamento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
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
            if (luzEnabled) {
                FieldLabel("Tipo")
                KindSelector(selected = kind, onSelect = { kind = it })
            }

            FieldLabel("Data")
            OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.DateRange, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(date.formatLong(), Modifier.weight(1f), textAlign = TextAlign.Start)
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Valor") },
                suffix = { Text("€") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Estado", style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (paid) "Pago" else "Por pagar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = paid, onCheckedChange = { paid = it })
            }
            if (!paid) {
                Text(
                    "Fica pendente no Início até marcares como pago.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FieldLabel("Meses cobertos")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { monthPickerFor = 0 }, modifier = Modifier.weight(1f)) {
                    Column {
                        Text("De", style = MaterialTheme.typography.labelSmall)
                        Text(from.toYm().ymLongLabel(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                OutlinedButton(onClick = { monthPickerFor = 1 }, modifier = Modifier.weight(1f)) {
                    Column {
                        Text("Até", style = MaterialTheme.typography.labelSmall)
                        Text(to.toYm().ymLongLabel(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text(
                if (monthCount > 0) {
                    "$monthCount ${if (monthCount == 1) "mês" else "meses"} · ${rangeLabel(from.toYm(), to.toYm())}"
                } else {
                    "O mês final tem de ser igual ou depois do inicial."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (monthCount > 0) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            )

            FieldLabel("Extras (opcional)")
            extras.forEachIndexed { index, draft ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { value ->
                            extras = extras.toMutableList().also { it[index] = draft.copy(name = value) }
                        },
                        label = { Text("Descrição") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = draft.amount,
                        onValueChange = { value ->
                            extras = extras.toMutableList().also { it[index] = draft.copy(amount = value) }
                        },
                        label = { Text("Valor") },
                        suffix = { Text("€") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.width(112.dp),
                    )
                    IconButton(
                        onClick = {
                            extras = extras.toMutableList().also { it.removeAt(index) }
                        },
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Remover extra")
                    }
                }
            }
            OutlinedButton(
                onClick = { extras = extras + ExtraDraft("", "") },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("+ Adicionar extra")
            }

            if (effectiveKind == KIND_LUZ) {
                OutlinedTextField(
                    value = kwhText,
                    onValueChange = { value -> kwhText = value.filter { it.isDigit() } },
                    label = { Text("Leitura do contador (kWh)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            FieldLabel("Comprovativo")
            val attachment = attachmentPath
            if (attachment != null) {
                AttachmentPreview(attachment)
                TextButton(onClick = { attachmentPath = null }) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Remover comprovativo")
                }
            } else {
                OutlinedButton(onClick = { pickImage.launch("*/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Anexar imagem ou PDF")
                }
            }

            Button(
                onClick = ::trySave,
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text("Guardar pagamento")
            }

            val current = existing
            if (current != null) {
                OutlinedButton(
                    onClick = { vm.delete(current) { onBack() } },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Apagar pagamento")
                }
            }
        }
        }
    }

    if (duplicateMonths.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { duplicateMonths = emptyList() },
            title = { Text("Meses já pagos") },
            text = {
                Text(
                    "Estes meses já estão cobertos por outro pagamento:\n\n" +
                        duplicateMonths.joinToString(", ") { it.ymLongLabel() } +
                        "\n\nGuardar mesmo assim?",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        duplicateMonths = emptyList()
                        saveNow()
                    },
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { duplicateMonths = emptyList() }) { Text("Cancelar") }
            },
        )
    }
}

private data class ExtraDraft(val name: String, val amount: String)

private val ExtraDraftsSaver = Saver<List<ExtraDraft>, ArrayList<String>>(
    save = { list -> ArrayList(list.map { "${it.name}\u001F${it.amount}" }) },
    restore = { list ->
        list.map { entry ->
            val parts = entry.split('\u001F', limit = 2)
            ExtraDraft(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "" })
        }
    },
)

private val LocalDateSaver = Saver<LocalDate, Long>(
    save = { it.toEpochDay() },
    restore = { LocalDate.ofEpochDay(it) },
)

private val YearMonthSaver = Saver<YearMonth, Int>(
    save = { it.toYm() },
    restore = { it.toYearMonth() },
)

@Composable
private fun FieldLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge)
}
