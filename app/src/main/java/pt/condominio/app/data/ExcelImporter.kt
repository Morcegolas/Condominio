package pt.condominio.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.domain.MONTH_NAMES
import pt.condominio.app.domain.ym
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Importa a folha "Pagamentos Condominio" sem dependências externas:
 * lê o .xlsx como ZIP + XML (sharedStrings, workbook, rels e folhas).
 *
 * Folhas anuais: blocos de 11 linhas a partir da linha 3
 * (data, valor, pago, mês inicial, mês final, notas).
 * Folha Histórico: data na coluna A e valor na coluna C.
 */
class ExcelImporter(private val context: Context? = null) {

    suspend fun parse(uri: Uri): List<Payment> = withContext(Dispatchers.IO) {
        val stream = context?.contentResolver?.openInputStream(uri)
            ?: throw IllegalArgumentException("Não foi possível abrir o ficheiro.")
        stream.use { parse(it) }
    }

    /** Lê o .xlsx de um stream, sem Uri — usável em testes JVM. */
    internal fun parse(input: InputStream): List<Payment> =
        parseEntries(readZipEntries(input))

    private fun parseEntries(entries: Map<String, ByteArray>): List<Payment> {
        val shared = entries["xl/sharedStrings.xml"]?.let(::parseSharedStrings) ?: emptyList()
        val sheets = resolveSheets(entries)

        // A folha da luz da garagem tem um separador "Datas" (formato antigo) ou "Resumo" (novo).
        if (sheets.any { it.first == "Resumo" }) {
            return parseLuzTabular(sheets, entries, shared)
        }
        if (sheets.any { it.first == "Datas" }) {
            return parseLuz(sheets, entries, shared)
        }

        val payments = mutableListOf<Payment>()

        for ((name, path) in sheets) {
            val xml = entries[path] ?: continue
            val rows = parseSheet(xml, shared)
            when {
                name.contains("Hist", ignoreCase = true) -> payments += parseHistory(rows)
                name.trim().matches(Regex("\\d{4}")) -> {
                    val year = name.trim().toInt()
                    payments += parseYearSheet(rows, year)
                }
            }
        }
        return payments.sortedBy { it.dateEpochDay }
    }

    // ---------------------------------------------------------------- folhas

    private fun resolveSheets(entries: Map<String, ByteArray>): List<Pair<String, String>> {
        val workbook = entries["xl/workbook.xml"] ?: return emptyList()
        val rels = entries["xl/_rels/workbook.xml.rels"] ?: return emptyList()
        val relMap = parseRels(rels)
        val result = mutableListOf<Pair<String, String>>()

        val parser = newParser(workbook)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val name = parser.getAttributeValue(null, "name")
                var rid: String? = null
                for (i in 0 until parser.attributeCount) {
                    // "id" sem processamento de namespaces, "r:id" com ele.
                    val name = parser.getAttributeName(i)
                    if (name == "id" || name.endsWith(":id")) rid = parser.getAttributeValue(i)
                }
                val target = rid?.let { relMap[it] }
                if (name != null && target != null) {
                    val path = if (target.startsWith("/")) target.drop(1) else "xl/$target"
                    result += name to path
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseRels(xml: ByteArray): Map<String, String> {
        val map = HashMap<String, String>()
        val parser = newParser(xml)
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "Relationship") {
                val id = parser.getAttributeValue(null, "Id")
                val target = parser.getAttributeValue(null, "Target")
                if (id != null && target != null) map[id] = target
            }
            event = parser.next()
        }
        return map
    }

    private fun parseSharedStrings(xml: ByteArray): List<String> {
        val strings = mutableListOf<String>()
        val parser = newParser(xml)
        var current: StringBuilder? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> current = StringBuilder()
                    "t" -> current?.append(parser.nextText())
                }

                XmlPullParser.END_TAG -> if (parser.name == "si" && current != null) {
                    strings += current.toString()
                    current = null
                }
            }
            event = parser.next()
        }
        return strings
    }

    /** Linha -> coluna -> valor já resolvido (shared strings incluídas). */
    private fun parseSheet(xml: ByteArray, shared: List<String>): Map<Int, Map<Int, String>> {
        val rows = HashMap<Int, HashMap<Int, String>>()
        val parser = newParser(xml)

        var inCell = false
        var cellRef: String? = null
        var cellType: String? = null
        var value: String? = null
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "c" -> {
                        inCell = true
                        cellRef = parser.getAttributeValue(null, "r")
                        cellType = parser.getAttributeValue(null, "t")
                        value = null
                    }

                    "v" -> if (inCell) value = parser.nextText()

                    "t" -> if (inCell && cellType == "inlineStr") {
                        value = (value ?: "") + parser.nextText()
                    }
                }

                XmlPullParser.END_TAG -> if (parser.name == "c" && inCell) {
                    val ref = cellRef
                    if (ref != null) {
                        val raw = value
                        val resolved = when (cellType) {
                            "s" -> raw?.toIntOrNull()?.let { shared.getOrNull(it) }
                            "inlineStr", "str" -> raw
                            "b" -> if (raw == "1") "TRUE" else "FALSE"
                            else -> raw
                        }
                        if (!resolved.isNullOrEmpty()) {
                            val (col, row) = parseRef(ref)
                            if (row > 0 && col > 0) rows.getOrPut(row) { HashMap() }[col] = resolved
                        }
                    }
                    inCell = false
                    cellRef = null
                    cellType = null
                    value = null
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseRef(ref: String): Pair<Int, Int> {
        val letters = ref.takeWhile { it.isLetter() }
        val row = ref.dropWhile { it.isLetter() }.toIntOrNull() ?: 0
        var col = 0
        for (ch in letters) col = col * 26 + (ch.uppercaseChar() - 'A' + 1)
        return col to row
    }

    // ------------------------------------------------------------ luz garagem

    private fun parseLuz(
        sheets: List<Pair<String, String>>,
        entries: Map<String, ByteArray>,
        shared: List<String>,
    ): List<Payment> {
        val raw = mutableListOf<Payment>()
        for ((name, path) in sheets) {
            val xml = entries[path] ?: continue
            val rows = parseSheet(xml, shared)
            when {
                name.contains("Hist", ignoreCase = true) -> raw += parseLuzHistory(rows)
                name.trim().matches(Regex("\\d{4}")) -> raw += parseLuzYear(rows, name.trim().toInt())
            }
        }
        // O mesmo pagamento pode aparecer no histórico e num ano: remove repetidos.
        return raw.distinctBy { it.monthFrom to it.amountCents }.sortedBy { it.dateEpochDay }
    }

    private fun parseLuzYear(rows: Map<Int, Map<Int, String>>, sheetYear: Int): List<Payment> {
        val result = mutableListOf<Payment>()
        for (index in 0 until 12) {
            val base = 6 + index * 9
            val cost = rows[base + 4]?.get(2)?.toDoubleOrNull() ?: continue
            if (cost <= 0) continue

            val paidText = rows[base + 6]?.get(2).orEmpty()
            val paid = paidText.contains("Sim", ignoreCase = true) || paidText.contains("✅")
            val paidDate = rows[base + 7]?.get(2)?.toDoubleOrNull()?.let(::excelDate)
            val sheetMonth = ym(sheetYear, index + 1)
            val month = if (paid && paidDate != null) ym(paidDate.year, paidDate.monthValue) else sheetMonth
            val date = (if (paid) paidDate else null) ?: LocalDate.of(sheetYear, index + 1, 1)
            val reading = rows[base + 1]?.get(2)?.toDoubleOrNull()?.roundToInt()

            result += Payment(
                dateEpochDay = date.toEpochDay(),
                amountCents = (cost * 100).roundToLong(),
                paid = paid,
                monthFrom = month,
                monthTo = month,
                note = "",
                kind = KIND_LUZ,
                kwh = reading,
            )
        }
        return result
    }

    /** Formato novo: uma linha por mês, com leitura (kWh), pago e custo em colunas. */
    private fun parseLuzTabular(
        sheets: List<Pair<String, String>>,
        entries: Map<String, ByteArray>,
        shared: List<String>,
    ): List<Payment> {
        val result = mutableListOf<Payment>()
        for ((name, path) in sheets) {
            if (!name.trim().matches(Regex("\\d{4}"))) continue
            val rows = parseSheet(entries[path] ?: continue, shared)
            val year = name.trim().toInt()
            for (row in 6..17) {
                val cells = rows[row] ?: continue
                val month = monthIndex(cells[5]) ?: continue
                val reading = cells[6]?.toDoubleOrNull()?.roundToInt()
                val paid = cells[3]?.contains("✓") == true
                val paidDate = cells[4]?.toDoubleOrNull()?.let(::excelDate)
                val cost = cells[9]?.toDoubleOrNull() ?: continue
                if (cost <= 0) continue

                val m = ym(year, month)
                val date = (if (paid) paidDate else null) ?: LocalDate.of(year, month, 1)
                result += Payment(
                    dateEpochDay = date.toEpochDay(),
                    amountCents = (cost * 100).roundToLong(),
                    paid = paid,
                    monthFrom = m,
                    monthTo = m,
                    note = "",
                    kind = KIND_LUZ,
                    kwh = reading,
                )
            }
        }
        return result.distinctBy { it.monthFrom to it.amountCents }.sortedBy { it.dateEpochDay }
    }

    private fun parseLuzHistory(rows: Map<Int, Map<Int, String>>): List<Payment> {        val result = mutableListOf<Payment>()
        var year = 0
        for (row in rows.keys.sorted()) {
            val cells = rows[row] ?: continue
            val label = cells[1] ?: continue
            val yearMatch = Regex("(\\d{4})").find(label)
            if (label.startsWith("📁") && yearMatch != null) {
                year = yearMatch.groupValues[1].toInt()
                continue
            }
            if (year == 0 || !label.startsWith("✅")) continue
            val amount = cells[3]?.toDoubleOrNull() ?: continue
            if (amount <= 0) continue
            val month = monthIndex(label.substringAfter("✅").trim()) ?: continue
            val m = ym(year, month)
            result += Payment(
                dateEpochDay = LocalDate.of(year, month, 1).toEpochDay(),
                amountCents = (amount * 100).roundToLong(),
                paid = true,
                monthFrom = m,
                monthTo = m,
                note = "",
                kind = KIND_LUZ,
            )
        }
        return result
    }

    // ------------------------------------------------------------ pagamentos

    private fun parseYearSheet(rows: Map<Int, Map<Int, String>>, sheetYear: Int): List<Payment> {
        val result = mutableListOf<Payment>()
        val maxRow = rows.keys.maxOrNull() ?: 0
        var start = 3
        while (start <= maxRow) {
            val dateSerial = rows[start + 1]?.get(2)?.toDoubleOrNull()
            val amount = rows[start + 2]?.get(2)?.toDoubleOrNull()
            val paidText = rows[start + 3]?.get(2).orEmpty()
            val fromMonth = monthIndex(rows[start + 4]?.get(2))
            val toMonth = monthIndex(rows[start + 5]?.get(2))
            val note = listOfNotNull(
                rows[start + 6]?.get(2),
                rows[start + 7]?.get(2),
                rows[start + 8]?.get(2),
            ).joinToString(". ").trim().ifEmpty { rows[start + 9]?.get(2).orEmpty() }

            val date = dateSerial?.let(::excelDate)
                ?: fromMonth?.let { LocalDate.of(sheetYear, it, 1) }

            if (date != null && amount != null && amount > 0) {
                val from = fromMonth ?: date.monthValue
                val to = toMonth ?: from
                val (fromYm, toYm) = monthRange(date, from, to)
                result += Payment(
                    dateEpochDay = date.toEpochDay(),
                    amountCents = (amount * 100).roundToLong(),
                    paid = paidText.contains("Sim", ignoreCase = true) || paidText.contains("✅"),
                    monthFrom = fromYm,
                    monthTo = toYm,
                    note = note,
                )
            }
            start += 11
        }
        return result
    }

    private fun parseHistory(rows: Map<Int, Map<Int, String>>): List<Payment> {
        val result = mutableListOf<Payment>()
        for (cells in rows.values) {
            val serial = cells[1]?.toDoubleOrNull() ?: continue
            val amount = cells[3]?.toDoubleOrNull() ?: continue
            if (serial < 20000 || amount <= 0) continue
            val date = excelDate(serial)
            result += Payment(
                dateEpochDay = date.toEpochDay(),
                amountCents = (amount * 100).roundToLong(),
                paid = true,
                monthFrom = ym(date.year, date.monthValue),
                monthTo = ym(date.year, date.monthValue),
                note = "Importado do histórico",
            )
        }
        return result
    }

    /** Resolve meses de início/fim relativamente à data (intervalos que atravessam o ano). */
    private fun monthRange(date: LocalDate, from: Int, to: Int): Pair<Int, Int> {
        val fromYear = if (from > to && date.monthValue <= to) date.year - 1 else date.year
        var toYear = fromYear
        if (to < from) toYear += 1
        return ym(fromYear, from) to ym(toYear, to)
    }

    private fun monthIndex(raw: String?): Int? {
        if (raw == null) return null
        val normalized = raw.trim().lowercase().replace("ç", "c")
        val index = MONTH_NAMES.indexOfFirst { it.lowercase().replace("ç", "c") == normalized }
        return if (index >= 0) index + 1 else null
    }

    private fun excelDate(serial: Double): LocalDate = EXCEL_EPOCH.plusDays(serial.toLong())

    /** Parser XmlPull configurado — funciona no Android e nos testes JVM (kxml2). */
    private fun newParser(xml: ByteArray): XmlPullParser =
        XmlPullParserFactory.newInstance().newPullParser().apply {
            setInput(ByteArrayInputStream(xml), null)
        }

    private companion object {
        val EXCEL_EPOCH: LocalDate = LocalDate.of(1899, 12, 30)
    }
}
