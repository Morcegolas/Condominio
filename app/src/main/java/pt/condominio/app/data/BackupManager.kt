package pt.condominio.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import pt.condominio.app.data.model.ExtraItem
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.domain.extrasSummary
import pt.condominio.app.data.model.Reading
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupData(
    val payments: List<Payment> = emptyList(),
    val readings: List<Reading> = emptyList(),
)

/**
 * Backup em ZIP (backup.json + comprovativos), restauro e exportação CSV.
 */
class BackupManager(private val context: Context) {

    fun attachmentsDir(): File = File(context.filesDir, "attachments").apply { mkdirs() }

    fun readingsDir(): File = File(context.filesDir, "readings").apply { mkdirs() }

    fun saveReadingPhoto(uri: Uri): String? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val file = File(readingsDir(), "leitura_${System.currentTimeMillis()}.${extensionFor(uri)}")
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        return file.absolutePath
    }

    fun saveAttachment(uri: Uri): String? {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val file = File(attachmentsDir(), "att_${System.currentTimeMillis()}.${extensionFor(uri)}")
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        return file.absolutePath
    }

    private fun extensionFor(uri: Uri): String {
        val mime = context.contentResolver.getType(uri).orEmpty()
        return when {
            mime.contains("png") -> "png"
            mime.contains("pdf") -> "pdf"
            mime.contains("webp") -> "webp"
            mime.contains("gif") -> "gif"
            else -> "jpg"
        }
    }

    suspend fun exportZip(
        out: OutputStream,
        payments: List<Payment>,
        readings: List<Reading>,
        condominio: String,
    ) = withContext(Dispatchers.IO) {
        writeBackupZip(out, payments, readings, condominio)
    }

    suspend fun restore(input: InputStream): BackupData = withContext(Dispatchers.IO) {
        restoreBackupFiles(input, attachmentsDir(), readingsDir())
    }

    fun exportCsv(out: OutputStream, payments: List<Payment>) {
        val writer = out.bufferedWriter(Charsets.UTF_8)
        writer.write("\uFEFF")
        writer.write("Data;Valor;Pago;Tipo;Mês início;Mês fim;kWh;Nota\n")
        val locale = Locale("pt", "PT")
        payments.sortedBy { it.dateEpochDay }.forEach { payment ->
            val date = LocalDate.ofEpochDay(payment.dateEpochDay)
            val dateText = "%02d/%02d/%04d".format(date.dayOfMonth, date.monthValue, date.year)
            val value = String.format(locale, "%.2f", payment.amountCents / 100.0).replace('.', ',')
            val note = (payment.extrasSummary() ?: "").replace(";", ",").replace("\n", " ")
            val paid = if (payment.paid) "Sim" else "Não"
            val kind = if (payment.kind == KIND_LUZ) "Luz garagem" else "Condomínio"
            writer.write("$dateText;$value;$paid;$kind;${payment.monthFrom};${payment.monthTo};${payment.kwh ?: ""};$note\n")
        }
        writer.flush()
    }
}

/**
 * Escreve o ZIP do backup em streaming: os ficheiros são copiados um a um
 * para o ZIP, nunca todos carregados para memória.
 */
internal fun writeBackupZip(
    out: OutputStream,
    payments: List<Payment>,
    readings: List<Reading>,
    condominio: String,
) {
    ZipOutputStream(out).use { zip ->
        val written = HashSet<String>()
        val array = JSONArray()
        for (payment in payments) {
            val obj = JSONObject()
            obj.put("dateEpochDay", payment.dateEpochDay)
            obj.put("amountCents", payment.amountCents)
            obj.put("paid", payment.paid)
            obj.put("monthFrom", payment.monthFrom)
            obj.put("monthTo", payment.monthTo)
            obj.put("note", payment.note)
            obj.put("kind", payment.kind)
            obj.put("kwh", payment.kwh ?: JSONObject.NULL)
            obj.put("extrasCents", payment.extrasCents ?: JSONObject.NULL)
            payment.extras?.takeIf { it.isNotEmpty() }?.let { list ->
                val extrasArray = JSONArray()
                list.forEach { item ->
                    extrasArray.put(
                        JSONObject().put("name", item.name).put("amountCents", item.amountCents),
                    )
                }
                obj.put("extras", extrasArray)
            }

            payment.attachmentPath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    obj.put("attachment", file.name)
                    if (written.add(file.name)) {
                        zip.putNextEntry(ZipEntry("attachments/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            array.put(obj)
        }

        val readingsArray = JSONArray()
        for (reading in readings) {
            val obj = JSONObject()
            obj.put("dateEpochDay", reading.dateEpochDay)
            obj.put("kwh", reading.kwh)
            obj.put("email", reading.email)
            obj.put("message", reading.message)
            obj.put("sent", reading.sent)
            reading.photoPath?.let { path ->
                val file = File(path)
                if (file.exists()) {
                    obj.put("photo", file.name)
                    if (written.add("readings/${file.name}")) {
                        zip.putNextEntry(ZipEntry("readings/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            readingsArray.put(obj)
        }

        val root = JSONObject()
        root.put("version", 2)
        root.put("createdAt", LocalDate.now().toString())
        root.put("condominio", condominio)
        root.put("payments", array)
        root.put("readings", readingsArray)

        zip.putNextEntry(ZipEntry("backup.json"))
        zip.write(root.toString(2).toByteArray())
        zip.closeEntry()

        zip.putNextEntry(ZipEntry("README.txt"))
        zip.write(
            (
                "Backup da aplicação Condominio (pagamentos ao condomínio).\n\n" +
                    "backup.json  - dados dos pagamentos e leituras\n" +
                    "attachments/ - comprovativos dos pagamentos\n" +
                    "readings/    - fotografias das leituras\n"
                ).toByteArray(Charsets.UTF_8),
        )
        zip.closeEntry()
    }
}

/**
 * Lê o ZIP do backup em streaming: só o backup.json (pequeno) fica em
 * memória, os anexos vão direto para as pastas. Os nomes das entradas são
 * validados, pelo que um ZIP manipulado não consegue escrever fora delas.
 */
internal fun restoreBackupFiles(
    input: InputStream,
    attachmentsDir: File,
    readingsDir: File,
): BackupData {
    attachmentsDir.mkdirs()
    readingsDir.mkdirs()

    var json: String? = null
    val attachments = HashMap<String, File>()
    val photos = HashMap<String, File>()

    try {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    when {
                        entry.name == "backup.json" ->
                            json = zip.readBytes().toString(Charsets.UTF_8)
                        entry.name.startsWith("attachments/") ->
                            extractEntry(zip, entry.name.removePrefix("attachments/"), attachmentsDir, attachments)
                        entry.name.startsWith("readings/") ->
                            extractEntry(zip, entry.name.removePrefix("readings/"), readingsDir, photos)
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return readBackup(json, attachments, photos)
    } catch (e: Exception) {
        // Backup inválido ou ZIP cortado a meio: não deixar ficheiros para trás.
        attachments.values.forEach { it.delete() }
        photos.values.forEach { it.delete() }
        throw e
    }
}

/** Constrói os dados a partir do backup.json e dos ficheiros já extraídos. */
private fun readBackup(
    json: String?,
    attachments: Map<String, File>,
    photos: Map<String, File>,
): BackupData {
    val root = JSONObject(
        json ?: throw IllegalArgumentException("O ficheiro não é um backup válido (falta backup.json)."),
    )
    // Aceita backups v1 (sem extras por item) e v2 (com extras).
    require(root.optInt("version", 0) in 1..2) { "Versão de backup não suportada." }

    val array = root.getJSONArray("payments")
    val payments = mutableListOf<Payment>()
    val referencedAttachments = HashSet<String>()

    for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        val attachmentName = obj.optString("attachment").takeIf { it.isNotEmpty() }
        if (attachmentName != null) referencedAttachments.add(attachmentName)
        val kwh = if (obj.has("kwh") && !obj.isNull("kwh")) obj.getInt("kwh") else null
        val extrasCents = if (obj.has("extrasCents") && !obj.isNull("extrasCents")) obj.getLong("extrasCents") else null
        val extras = obj.optJSONArray("extras")?.let { array ->
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                ExtraItem(item.optString("name"), item.optLong("amountCents"))
            }
        }?.takeIf { it.isNotEmpty() }
        payments += Payment(
            dateEpochDay = obj.getLong("dateEpochDay"),
            amountCents = obj.getLong("amountCents"),
            paid = obj.getBoolean("paid"),
            monthFrom = obj.getInt("monthFrom"),
            monthTo = obj.getInt("monthTo"),
            note = obj.optString("note"),
            attachmentPath = attachmentName?.let { attachments[it]?.absolutePath },
            kind = obj.optInt("kind", 0),
            kwh = kwh,
            extrasCents = extrasCents,
            extras = extras,
        )
    }

    val readings = mutableListOf<Reading>()
    val referencedPhotos = HashSet<String>()
    val readingsArray = root.optJSONArray("readings") ?: JSONArray()
    for (i in 0 until readingsArray.length()) {
        val obj = readingsArray.getJSONObject(i)
        val photoName = obj.optString("photo").takeIf { it.isNotEmpty() }
        if (photoName != null) referencedPhotos.add(photoName)
        readings += Reading(
            dateEpochDay = obj.getLong("dateEpochDay"),
            kwh = obj.getInt("kwh"),
            photoPath = photoName?.let { photos[it]?.absolutePath },
            email = obj.optString("email"),
            message = obj.optString("message"),
            sent = obj.optBoolean("sent"),
        )
    }

    // Ficheiros extraídos que o backup.json não referencia são removidos.
    attachments.forEach { (name, file) -> if (name !in referencedAttachments) file.delete() }
    photos.forEach { (name, file) -> if (name !in referencedPhotos) file.delete() }

    return BackupData(payments, readings)
}

/** Extrai a entrada atual do ZIP para [dir], com nome validado (sem caminhos). */
private fun extractEntry(
    zip: ZipInputStream,
    rawName: String,
    dir: File,
    saved: MutableMap<String, File>,
) {
    val name = safeBaseName(rawName) ?: return
    val file = File(dir, name)
    // Defesa extra: o ficheiro tem mesmo de ficar dentro de dir.
    if (!file.canonicalPath.startsWith(dir.canonicalPath + File.separator)) return
    file.outputStream().use { zip.copyTo(it) }
    saved[name] = file
}

/** Aceita apenas nomes de ficheiro simples; rejeita caminhos (proteção contra Zip Slip). */
private fun safeBaseName(name: String): String? {
    if (name.isEmpty() || name == "." || name == "..") return null
    if ('/' in name || '\\' in name) return null
    return name
}

/** Apaga ficheiros órfãos (sem registo correspondente) das pastas indicadas. */
internal fun deleteUnreferencedFiles(dirs: List<File>, referenced: Set<String>): Int {
    var deleted = 0
    for (dir in dirs) {
        dir.listFiles()?.forEach { file ->
            if (file.absolutePath !in referenced && file.delete()) deleted++
        }
    }
    return deleted
}
