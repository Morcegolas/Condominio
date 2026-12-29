package pt.condominio.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipFile

class CondominioExporterTest {

    @Test
    fun exportsYearSheets() {
        val payments = listOf(
            Payment(
                dateEpochDay = LocalDate.of(2026, 1, 27).toEpochDay(),
                amountCents = 14_080,
                paid = true,
                monthFrom = 202512,
                monthTo = 202601,
                note = "Desvio do orçamento",
            ),
            Payment(
                dateEpochDay = LocalDate.of(2026, 5, 30).toEpochDay(),
                amountCents = 27_739,
                paid = true,
                monthFrom = 202602,
                monthTo = 202605,
                note = "Seguro comum",
            ),
            Payment(
                dateEpochDay = LocalDate.of(2025, 12, 1).toEpochDay(),
                amountCents = 28_638,
                paid = true,
                monthFrom = 202512,
                monthTo = 202512,
            ),
        )

        val file = File(System.getProperty("java.io.tmpdir"), "condominio-export-test.xlsx")
        file.outputStream().use { CondominioExporter().export(it, payments) }

        assertTrue("O ficheiro deve ter conteúdo", file.length() > 0)
        ZipFile(file).use { zip ->
            assertTrue(zip.getEntry("xl/workbook.xml") != null)
            assertTrue(zip.getEntry("xl/styles.xml") != null)
            assertTrue(zip.getEntry("xl/worksheets/sheet1.xml") != null)
            assertTrue(zip.getEntry("xl/worksheets/sheet2.xml") != null)
        }
    }

    @Test
    fun exportsLuzSheets() {
        val payments = listOf(
            Payment(
                dateEpochDay = LocalDate.of(2026, 1, 5).toEpochDay(),
                amountCents = 386,
                paid = true,
                monthFrom = 202601,
                monthTo = 202601,
                kind = KIND_LUZ,
                kwh = 1200,
            ),
            Payment(
                dateEpochDay = LocalDate.of(2026, 2, 7).toEpochDay(),
                amountCents = 455,
                paid = false,
                monthFrom = 202602,
                monthTo = 202602,
                kind = KIND_LUZ,
                kwh = 1234,
            ),
        )

        val file = File(System.getProperty("java.io.tmpdir"), "luz-export-test.xlsx")
        file.outputStream().use { CondominioExporter().exportLuz(it, payments) }

        ZipFile(file).use { zip ->
            val workbook = zip.entryText("xl/workbook.xml")
            assertTrue("Deve ter a folha Resumo", workbook.contains("Resumo"))
            assertTrue("Deve ter a folha do ano", workbook.contains("2026"))

            // A folha do ano (sheet2) segue o layout que a importação lê:
            // dados nas linhas 6 e 7, colunas C (pago), E (mês), F (leitura), J (custo).
            val sheet = zip.entryText("xl/worksheets/sheet2.xml")
            assertTrue(sheet.contains("<row r=\"6\">"))
            assertTrue(sheet.contains("Janeiro"))
            assertTrue(sheet.contains("✓"))
            assertTrue(sheet.contains("<v>1200</v>"))
            assertTrue(sheet.contains("3.86"))
            assertTrue(sheet.contains("<row r=\"7\">"))
            assertTrue(sheet.contains("Fevereiro"))
            assertTrue(sheet.contains("4.55"))
        }
    }

    @Test
    fun splitsMultiMonthLuzPayments() {
        val payment = Payment(
            dateEpochDay = LocalDate.of(2026, 3, 2).toEpochDay(),
            amountCents = 900,
            paid = true,
            monthFrom = 202601,
            monthTo = 202603,
            kind = KIND_LUZ,
        )

        val file = File(System.getProperty("java.io.tmpdir"), "luz-split-test.xlsx")
        file.outputStream().use { CondominioExporter().exportLuz(it, listOf(payment)) }

        ZipFile(file).use { zip ->
            val sheet = zip.entryText("xl/worksheets/sheet2.xml")
            // 9,00 € divididos por 3 meses = 3,00 € em cada linha.
            assertEquals(3, Regex("3\\.00").findAll(sheet).count())
        }
    }

    private fun ZipFile.entryText(name: String): String =
        getInputStream(getEntry(name))!!.readBytes().toString(Charsets.UTF_8)
}
