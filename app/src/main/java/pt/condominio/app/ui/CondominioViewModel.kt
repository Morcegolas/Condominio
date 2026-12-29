package pt.condominio.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.IntentCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pt.condominio.app.data.BackupManager
import pt.condominio.app.data.CondominioExporter
import pt.condominio.app.data.ExcelImporter
import pt.condominio.app.data.MeterOcr
import pt.condominio.app.data.Settings
import pt.condominio.app.data.SettingsRepository
import pt.condominio.app.data.deleteUnreferencedFiles
import pt.condominio.app.data.db.AppDatabase
import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.data.model.Reading
import pt.condominio.app.domain.SharedEmailParser
import pt.condominio.app.domain.formatKwh
import java.io.File
import java.time.LocalDate

class CondominioViewModel(private val app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val dao = db.paymentDao()
    private val readingDao = db.readingDao()
    private val settingsRepo = SettingsRepository(app)
    private val backup = BackupManager(app)
    private val importer = ExcelImporter(app)
    private val exporter = CondominioExporter()

    init {
        // Arranque: apaga anexos e fotografias que já não têm registo.
        viewModelScope.launch {
            val referenced = HashSet<String>()
            dao.getAll().forEach { payment -> payment.attachmentPath?.let { referenced.add(it) } }
            readingDao.getAll().forEach { reading -> reading.photoPath?.let { referenced.add(it) } }
            withContext(Dispatchers.IO) {
                deleteUnreferencedFiles(
                    listOf(backup.attachmentsDir(), backup.readingsDir()),
                    referenced,
                )
            }
        }
    }

    val payments = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val readings = readingDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings = settingsRepo.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())

    private val _selectedYear = MutableStateFlow(LocalDate.now().year)
    val selectedYear = _selectedYear.asStateFlow()

    private val _selectedKind = MutableStateFlow(KIND_CONDOMINIO)
    val selectedKind = _selectedKind.asStateFlow()

    private val _message = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val message = _message.asSharedFlow()

    private val _sharedDraft = MutableStateFlow<SharedEmailParser.Draft?>(null)
    val sharedDraft = _sharedDraft.asStateFlow()

    private val _sharedError = MutableStateFlow<String?>(null)
    val sharedError = _sharedError.asStateFlow()

    fun handleSharedIntent(intent: Intent) = viewModelScope.launch {
        val uri = sharedUri(intent)
        val textExtra = intent.getStringExtra(Intent.EXTRA_TEXT)
        Log.d(TAG, "Partilha: acao=${intent.action}, tipo=${intent.type}, flags=${intent.flags}, uri=$uri")

        // O Spark (e outras apps) envia o PDF sem tipo MIME: tentamos sempre o ficheiro.
        val pdfResult = uri?.let { extractPdfText(it) }
        val pdfText = pdfResult?.getOrNull()

        val text: String = when {
            !pdfText.isNullOrBlank() -> pdfText
            !textExtra.isNullOrBlank() -> {
                Log.d(TAG, "PDF ilegível; a usar o texto do email.")
                textExtra
            }

            else -> {
                val cause = pdfResult?.exceptionOrNull()
                _sharedError.value = when {
                    uri == null -> "Não encontrei texto no documento partilhado."
                    cause is SecurityException ->
                        "Sem permissão para ler o ficheiro partilhado. Tenta partilhar outra vez."
                    cause != null ->
                        "Não consegui ler o PDF (${cause.javaClass.simpleName})."
                    else ->
                        "O PDF não tem texto selecionável (pode ser digitalizado)."
                }
                return@launch
            }
        }

        val draft = SharedEmailParser.parse(text)
        if (draft == null) {
            _sharedError.value = "Não reconheci o valor nem o mês no documento."
        } else {
            _sharedDraft.value = draft
        }
    }

    fun consumeSharedDraft() {
        _sharedDraft.value = null
    }

    fun dismissSharedError() {
        _sharedError.value = null
    }

    private fun sharedUri(intent: Intent): Uri? {
        IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let { return it }
        @Suppress("DEPRECATION")
        intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()?.let { return it }
        val clip = intent.clipData ?: return null
        for (i in 0 until clip.itemCount) {
            clip.getItemAt(i).uri?.let { return it }
        }
        return null
    }

    private suspend fun extractPdfText(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            app.contentResolver.openInputStream(uri)?.use { input ->
                PDDocument.load(input).use { document -> PDFTextStripper().getText(document) }
            } ?: throw IllegalStateException("Ficheiro indisponível.")
        }
    }

    private companion object {
        const val TAG = "Condominio"
    }

    fun setSelectedYear(year: Int) {
        _selectedYear.value = year
    }

    fun setSelectedKind(kind: Int) {
        _selectedKind.value = kind
    }

    fun notify(text: String) {
        _message.tryEmit(text)
    }

    fun save(payment: Payment, onDone: () -> Unit = {}) = viewModelScope.launch {
        if (payment.id == 0L) {
            dao.insert(payment)
        } else {
            val oldPath = dao.getById(payment.id)?.attachmentPath
            dao.update(payment)
            if (oldPath != null && oldPath != payment.attachmentPath) {
                withContext(Dispatchers.IO) { runCatching { File(oldPath).delete() } }
            }
        }
        onDone()
        _message.emit("Pagamento guardado.")
    }

    fun delete(payment: Payment, onDone: () -> Unit = {}) = viewModelScope.launch {
        dao.delete(payment)
        payment.attachmentPath?.let { path ->
            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
        }
        onDone()
        _message.emit("Pagamento apagado.")
    }

    fun markPaid(payment: Payment) = viewModelScope.launch {
        // Só muda o estado; a data de registo fica como está.
        dao.update(payment.copy(paid = true))
        _message.emit("Marcado como pago.")
    }

    fun importExcel(uri: Uri) = viewModelScope.launch {
        try {
            val imported = importer.parse(uri)
            db.withTransaction {
                // Cada importação substitui apenas os dados do seu tipo.
                imported.groupBy { it.kind }.forEach { (kind, list) ->
                    dao.deleteByKind(kind)
                    dao.insertAll(list)
                }
            }
            val label = if (imported.isNotEmpty() && imported.all { it.kind == KIND_LUZ }) {
                "luz da garagem"
            } else {
                "condomínio"
            }
            _message.emit("Importados ${imported.size} pagamentos ($label).")
        } catch (e: Exception) {
            _message.emit("Falha ao importar: ${e.message}")
        }
    }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        try {
            val all = dao.getAll()
            val allReadings = readingDao.getAll()
            val condominio = settingsRepo.current().condominio
            app.contentResolver.openOutputStream(uri)?.use { out ->
                backup.exportZip(out, all, allReadings, condominio)
            } ?: error("Não foi possível abrir o destino.")
            settingsRepo.update { it.copy(lastBackupMillis = System.currentTimeMillis()) }
            _message.emit("Backup criado (${all.size} pagamentos, ${allReadings.size} leituras).")
        } catch (e: Exception) {
            _message.emit("Falha no backup: ${e.message}")
        }
    }

    fun restoreBackup(uri: Uri) = viewModelScope.launch {
        try {
            val data = app.contentResolver.openInputStream(uri)?.use {
                backup.restore(it)
            } ?: error("Não foi possível abrir o ficheiro.")
            db.withTransaction {
                dao.deleteAll()
                dao.insertAll(data.payments)
                readingDao.deleteAll()
                readingDao.insertAll(data.readings)
            }
            _message.emit("Restaurados ${data.payments.size} pagamentos e ${data.readings.size} leituras.")
        } catch (e: Exception) {
            _message.emit("Falha ao restaurar: ${e.message}")
        }
    }

    fun exportCsv(uri: Uri) = viewModelScope.launch {
        try {
            val all = dao.getAll()
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    backup.exportCsv(out, all)
                } ?: error("Não foi possível abrir o destino.")
            }
            _message.emit("CSV exportado (${all.size} pagamentos).")
        } catch (e: Exception) {
            _message.emit("Falha ao exportar: ${e.message}")
        }
    }

    fun exportExcel(uri: Uri) = viewModelScope.launch {
        try {
            val all = dao.getAll()
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    exporter.export(out, all)
                } ?: error("Não foi possível abrir o destino.")
            }
            _message.emit("Excel exportado.")
        } catch (e: Exception) {
            _message.emit("Falha ao exportar: ${e.message}")
        }
    }

    fun exportLuzExcel(uri: Uri) = viewModelScope.launch {
        try {
            val all = dao.getAll()
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    exporter.exportLuz(out, all)
                } ?: error("Não foi possível abrir o destino.")
            }
            _message.emit("Excel da luz exportado.")
        } catch (e: Exception) {
            _message.emit("Falha ao exportar: ${e.message}")
        }
    }

    suspend fun saveAttachment(uri: Uri): String? =
        withContext(Dispatchers.IO) { backup.saveAttachment(uri) }

    suspend fun saveReadingPhoto(uri: Uri): String? =
        withContext(Dispatchers.IO) { backup.saveReadingPhoto(uri) }

    fun saveReading(reading: Reading, onSaved: (Reading) -> Unit = {}) = viewModelScope.launch {
        val id = readingDao.insert(reading)
        onSaved(reading.copy(id = id))
    }

    fun markReadingSent(reading: Reading) = viewModelScope.launch {
        readingDao.update(reading.copy(sent = true))
    }

    fun deleteReading(reading: Reading) = viewModelScope.launch {
        readingDao.delete(reading)
        reading.photoPath?.let { path ->
            withContext(Dispatchers.IO) { runCatching { File(path).delete() } }
        }
    }

    private val _meterOcrBusy = MutableStateFlow(false)
    val meterOcrBusy = _meterOcrBusy.asStateFlow()

    private val _meterKwh = MutableStateFlow<Int?>(null)
    val meterKwh = _meterKwh.asStateFlow()

    fun consumeMeterKwh() {
        _meterKwh.value = null
    }

    /** Lê o contador na fotografia e devolve o valor em kWh (ou avisa se não conseguir). */
    fun readMeterFromPhoto(path: String) = viewModelScope.launch {
        _meterOcrBusy.value = true
        val kwh = MeterOcr.readKwh(path)
        _meterOcrBusy.value = false
        if (kwh != null) {
            _meterKwh.value = kwh
            _message.emit("Contador lido: ${formatKwh(kwh)}. Confirma o valor.")
        } else {
            _message.emit("Não consegui ler o contador. Escreve o valor à mão.")
        }
    }

    suspend fun currentSettings(): Settings = settingsRepo.current()

    fun updateSettings(transform: (Settings) -> Settings) = viewModelScope.launch {
        settingsRepo.update(transform)
    }
}
