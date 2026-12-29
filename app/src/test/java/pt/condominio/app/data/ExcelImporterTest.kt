package pt.condominio.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDate

class ExcelImporterTest {

    /** O que a app exporta tem de voltar a entrar exatamente igual. */
    @Test
    fun condominioRoundTrip() {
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
                dateEpochDay = LocalDate.of(2026, 12, 20).toEpochDay(),
                amountCents = 6_545,
                paid = false,
                monthFrom = 202612,
                monthTo = 202612,
                note = "Extra",
            ),
        )
        val bytes = ByteArrayOutputStream()
        CondominioExporter().export(bytes, payments)

        val imported = ExcelImporter().parse(ByteArrayInputStream(bytes.toByteArray()))

        assertEquals(3, imported.size)
        val byNote = imported.associateBy { it.note }

        // Intervalo que atravessa o ano (Dez → Jan) volta com os anos inferidos
        // a partir da data do pagamento.
        val january = byNote.getValue("Desvio do orçamento")
        assertEquals(14_080L, january.amountCents)
        assertEquals(202512, january.monthFrom)
        assertEquals(202601, january.monthTo)
        assertEquals(LocalDate.of(2026, 1, 27).toEpochDay(), january.dateEpochDay)
        assertTrue(january.paid)

        val multi = byNote.getValue("Seguro comum")
        assertEquals(27_739L, multi.amountCents)
        assertEquals(202602, multi.monthFrom)
        assertEquals(202605, multi.monthTo)
        assertTrue(multi.paid)

        val unpaid = byNote.getValue("Extra")
        assertEquals(6_545L, unpaid.amountCents)
        assertEquals(202612, unpaid.monthFrom)
        assertEquals(false, unpaid.paid)
    }

    /** O export da luz (folha "Resumo" + linhas por mês) é reconhecido na importação. */
    @Test
    fun luzRoundTrip() {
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
        val bytes = ByteArrayOutputStream()
        CondominioExporter().exportLuz(bytes, payments)

        val imported = ExcelImporter().parse(ByteArrayInputStream(bytes.toByteArray()))

        assertEquals(2, imported.size)
        val january = imported.first { it.monthFrom == 202601 }
        assertEquals(386L, january.amountCents)
        assertTrue(january.paid)
        assertEquals(KIND_LUZ, january.kind)
        assertEquals(1200, january.kwh)
        assertEquals(LocalDate.of(2026, 1, 5).toEpochDay(), january.dateEpochDay)

        val february = imported.first { it.monthFrom == 202602 }
        assertEquals(455L, february.amountCents)
        assertEquals(false, february.paid)
        assertEquals(1234, february.kwh)
        // Sem data de pagamento escrita (linha não paga), a importação usa o
        // dia 1 do mês coberto.
        assertEquals(LocalDate.of(2026, 2, 1).toEpochDay(), february.dateEpochDay)
    }
}
