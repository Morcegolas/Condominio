package pt.condominio.app.data

import pt.condominio.app.data.model.KIND_CONDOMINIO
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import pt.condominio.app.domain.extrasSummary
import pt.condominio.app.domain.monthName
import pt.condominio.app.domain.monthsBetween
import pt.condominio.app.domain.ymMonth
import pt.condominio.app.domain.ymYear
import java.io.OutputStream
import java.math.BigDecimal
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Parte de um pagamento da luz atribuída a um mês coberto. */
private data class LuzPaymentShare(val payment: Payment, val shareCents: Long)

/**
 * Exporta os pagamentos para .xlsx sem dependências externas.
 *
 * Condomínio ([export]): uma folha por ano, blocos de 11 linhas (data, valor,
 * pago, mês inicial, mês final, notas) — o layout da folha original.
 * Luz da garagem ([exportLuz]): folha "Resumo" + uma folha por ano com uma
 * linha por mês, o layout que a importação reconhece automaticamente.
 */
class CondominioExporter {

    fun export(out: OutputStream, payments: List<Payment>) {
        val byYear = payments
            .filter { it.kind == KIND_CONDOMINIO }
            .groupBy { LocalDate.ofEpochDay(it.dateEpochDay).year }
            .toSortedMap()

        val sheets = if (byYear.isEmpty()) {
            listOf("Pagamentos" to emptySheet())
        } else {
            byYear.map { (year, list) -> year.toString() to yearSheet(year, list) }
        }

        writeWorkbook(out, sheets)
    }

    /**
     * Exporta a luz da garagem num .xlsx reimportável. Os pagamentos são
     * agrupados por mês coberto (é assim que a importação lê as folhas
     * anuais); um pagamento que cubra vários meses é dividido em partes
     * iguais, pelo que o total anual se mantém.
     */
    fun exportLuz(out: OutputStream, payments: List<Payment>) {
        val monthsByYear = HashMap<Int, HashMap<Int, MutableList<LuzPaymentShare>>>()
        payments.asSequence().filter { it.kind == KIND_LUZ }.forEach { payment ->
            val months = monthsBetween(payment.monthFrom, payment.monthTo)
            if (months.isEmpty()) return@forEach
            val share = payment.amountCents / months.size
            var remainder = payment.amountCents - share * months.size
            months.forEach { month ->
                val cents = share + if (remainder > 0) { remainder -= 1; 1 } else 0
                monthsByYear
                    .getOrPut(month.ymYear()) { HashMap() }
                    .getOrPut(month.ymMonth()) { mutableListOf() }
                    .add(LuzPaymentShare(payment, cents))
            }
        }
        val byYear = monthsByYear.toSortedMap()

        val sheets = if (byYear.isEmpty()) {
            listOf("Resumo" to resumoSheet(emptyMap()))
        } else {
            listOf("Resumo" to resumoSheet(byYear)) +
                byYear.map { (year, byMonth) -> year.toString() to luzYearSheet(year, byMonth) }
        }

        writeWorkbook(out, sheets)
    }

    // ---------------------------------------------------------------- condomínio

    private fun yearSheet(year: Int, payments: List<Payment>): String {
        val rows = StringBuilder()
        rows.append(row(1, textCell(1, 1, "Condominio - $year")))
        payments.sortedBy { it.dateEpochDay }.forEachIndexed { index, payment ->
            val base = 3 + index * 11
            val date = LocalDate.ofEpochDay(payment.dateEpochDay)
            rows.append(row(base + 1, numberCell(2, base + 1, excelSerial(date), DATE_STYLE)))
            rows.append(
                row(
                    base + 2,
                    numberCell(
                        2,
                        base + 2,
                        BigDecimal(payment.amountCents).movePointLeft(2).toPlainString(),
                        MONEY_STYLE,
                    ),
                ),
            )
            rows.append(row(base + 3, textCell(2, base + 3, if (payment.paid) "✅ Sim" else "⏳ Não")))
            rows.append(row(base + 4, textCell(2, base + 4, monthName(payment.monthFrom.ymMonth()))))
            rows.append(row(base + 5, textCell(2, base + 5, monthName(payment.monthTo.ymMonth()))))
            val note = payment.extrasSummary().orEmpty()
            if (note.isNotBlank()) {
                rows.append(row(base + 6, textCell(2, base + 6, note)))
            }
        }
        return worksheet(rows.toString())
    }

    private fun emptySheet(): String =
        worksheet(row(1, textCell(1, 1, "Sem pagamentos registados.")))

    // ---------------------------------------------------------------- luz garagem

    /**
     * Folha anual da luz: uma linha por mês, com os dados nas colunas que o
     * ExcelImporter.parseLuzTabular espera (linhas 6 a 17; C=pago, D=data,
     * E=mês, F=leitura, J=custo).
     */
    private fun luzYearSheet(year: Int, byMonth: Map<Int, List<LuzPaymentShare>>): String {
        val rows = StringBuilder()
        rows.append(row(1, textCell(1, 1, "Luz da garagem - $year")))
        rows.append(
            row(
                5,
                textCell(3, 5, "Pago") + textCell(4, 5, "Data") + textCell(5, 5, "Mês") +
                    textCell(6, 5, "Leitura (kWh)") + textCell(9, 5, "Custo (€)"),
            ),
        )
        for (month in 1..12) {
            val shares = byMonth[month] ?: continue
            val cents = shares.sumOf { it.shareCents }
            if (cents <= 0) continue
            val paid = shares.all { it.payment.paid }
            val kwh = shares.lastOrNull { it.payment.kwh != null }?.payment?.kwh
            val r = 5 + month

            val cells = StringBuilder()
            if (paid) {
                cells.append(textCell(3, r, "✓"))
                shares.filter { it.payment.paid }
                    .maxOfOrNull { it.payment.dateEpochDay }
                    ?.let { cells.append(numberCell(4, r, excelSerial(LocalDate.ofEpochDay(it)), DATE_STYLE)) }
            }
            cells.append(textCell(5, r, monthName(month)))
            kwh?.let { cells.append(numberCell(6, r, it.toString(), 0)) }
            cells.append(
                numberCell(9, r, BigDecimal(cents).movePointLeft(2).toPlainString(), MONEY_STYLE),
            )
            rows.append(row(r, cells.toString()))
        }
        return worksheet(rows.toString())
    }

    /** Folha de resumo por ano (a presença desta folha ativa a importação da luz). */
    private fun resumoSheet(byYear: Map<Int, Map<Int, List<LuzPaymentShare>>>): String {
        val rows = StringBuilder()
        rows.append(row(1, textCell(1, 1, "Luz da garagem - resumo")))
        rows.append(
            row(
                3,
                textCell(1, 3, "Ano") + textCell(3, 3, "Pago") +
                    textCell(5, 3, "Pagamentos") + textCell(7, 3, "Meses pagos"),
            ),
        )
        var r = 4
        for ((year, byMonth) in byYear) {
            val shares = byMonth.values.flatten()
            val paidCents = shares.asSequence()
                .filter { it.payment.paid }
                .distinctBy { it.payment.id }
                .sumOf { it.payment.amountCents }
            val paymentCount = shares.asSequence().distinctBy { it.payment.id }.count()
            var coveredMonths = 0
            for (month in byMonth.values) {
                if (month.any { it.payment.paid }) coveredMonths++
            }
            val cells = StringBuilder()
                .append(numberCell(1, r, year.toString(), 0))
                .append(numberCell(3, r, BigDecimal(paidCents).movePointLeft(2).toPlainString(), MONEY_STYLE))
                .append(numberCell(5, r, paymentCount.toString(), 0))
                .append(numberCell(7, r, coveredMonths.toString(), 0))
            rows.append(row(r, cells.toString()))
            r++
        }
        return worksheet(rows.toString())
    }

    // ---------------------------------------------------------------- células

    private fun worksheet(rows: String): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
            "<sheetData>$rows</sheetData></worksheet>"

    private fun row(number: Int, cells: String): String = "<row r=\"$number\">$cells</row>"

    private fun textCell(col: Int, row: Int, value: String): String =
        "<c r=\"${colLetter(col)}$row\" t=\"inlineStr\"><is><t xml:space=\"preserve\">" +
            "${escape(value)}</t></is></c>"

    private fun numberCell(col: Int, row: Int, value: String, style: Int): String =
        "<c r=\"${colLetter(col)}$row\" s=\"$style\"><v>$value</v></c>"

    private fun colLetter(col: Int): String {
        var value = col
        val result = StringBuilder()
        while (value > 0) {
            val rem = (value - 1) % 26
            result.insert(0, ('A' + rem))
            value = (value - 1) / 26
        }
        return result.toString()
    }

    private fun escape(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun excelSerial(date: LocalDate): String =
        (date.toEpochDay() + DAYS_TO_EXCEL_EPOCH).toString()

    // ---------------------------------------------------------------- pacote

    private fun writeWorkbook(out: OutputStream, sheets: List<Pair<String, String>>) {
        ZipOutputStream(out).use { zip ->
            zip.entry("[Content_Types].xml", contentTypes(sheets.size))
            zip.entry("_rels/.rels", ROOT_RELS)
            zip.entry("xl/workbook.xml", workbook(sheets.map { it.first }))
            zip.entry("xl/_rels/workbook.xml.rels", workbookRels(sheets.size))
            zip.entry("xl/styles.xml", STYLES)
            sheets.forEachIndexed { index, (_, xml) ->
                zip.entry("xl/worksheets/sheet${index + 1}.xml", xml)
            }
        }
    }

    private fun ZipOutputStream.entry(name: String, text: String) {
        putNextEntry(ZipEntry(name))
        write(text.toByteArray(Charsets.UTF_8))
        closeEntry()
    }

    private fun contentTypes(sheetCount: Int): String {
        val sheets = (1..sheetCount).joinToString("") {
            "<Override PartName=\"/xl/worksheets/sheet$it.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
        }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
            sheets + "</Types>"
    }

    private fun workbook(sheetNames: List<String>): String {
        val sheets = sheetNames.mapIndexed { index, name ->
            "<sheet name=\"${escape(name)}\" sheetId=\"${index + 1}\" r:id=\"rId${index + 1}\"/>"
        }.joinToString("")
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets>$sheets</sheets></workbook>"
    }

    private fun workbookRels(sheetCount: Int): String {
        val rels = (1..sheetCount).joinToString("") {
            "<Relationship Id=\"rId$it\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet$it.xml\"/>"
        }
        val styles = "<Relationship Id=\"rId${sheetCount + 1}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            rels + styles + "</Relationships>"
    }

    private companion object {
        const val DAYS_TO_EXCEL_EPOCH = 25569L
        const val DATE_STYLE = 1
        const val MONEY_STYLE = 2

        const val ROOT_RELS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>" +
                "</Relationships>"

        const val STYLES =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
                "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">" +
                "<fonts count=\"1\"><font><sz val=\"11\"/><name val=\"Calibri\"/><family val=\"2\"/></font></fonts>" +
                "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>" +
                "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
                "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
                "<cellXfs count=\"3\">" +
                "<xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>" +
                "<xf numFmtId=\"14\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
                "<xf numFmtId=\"4\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\" applyNumberFormat=\"1\"/>" +
                "</cellXfs>" +
                "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
                "</styleSheet>"
    }
}
