package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.condominio.app.data.model.ExtraItem
import pt.condominio.app.data.model.Payment
import java.time.LocalDate

class ExtrasTest {

    private fun payment(
        date: LocalDate,
        cents: Long,
        from: Int,
        to: Int,
        note: String = "",
        paid: Boolean = true,
        extrasCents: Long? = null,
        items: List<ExtraItem>? = null,
    ) = Payment(
        dateEpochDay = date.toEpochDay(),
        amountCents = cents,
        paid = paid,
        monthFrom = from,
        monthTo = to,
        note = note,
        extrasCents = extrasCents,
        extras = items,
    )

    private fun d(year: Int, month: Int, day: Int = 5) = LocalDate.of(year, month, day)

    /** Base do ano 2026: 65,45 €/mês. */
    private val base2026 = listOf(
        payment(d(2026, 7), 13_090, 202606, 202607),
        payment(d(2026, 9), 13_090, 202608, 202609),
        payment(d(2026, 10), 6_545, 202610, 202610),
    )

    @Test
    fun normalMonthsHaveNoExtras() {
        assertEquals(6_545L, ExtrasCalculator.monthlyBase(2026, base2026))
        assertEquals(0L, ExtrasCalculator.extrasByYear(base2026).values.sum())
    }

    @Test
    fun deviationAndInsuranceAreExtras() {
        val all = base2026 + listOf(
            payment(d(2026, 1), 14_080, 202601, 202601, note = "Desvio do orçamento"),
            payment(d(2026, 2), 27_739, 202602, 202605, note = "Seguro comum"),
        )
        assertEquals(9_094L, ExtrasCalculator.extrasByYear(all)[2026])
    }

    @Test
    fun installmentNotesFollowTheDifference() {
        // Quota 2023: 55,31 €/mês.
        val base2023 = listOf(
            payment(d(2023, 1), 5_531, 202301, 202301),
            payment(d(2023, 2), 5_531, 202302, 202302),
        )
        val all = base2023 + listOf(
            payment(d(2023, 3), 54_652, 202303, 202306, note = "Impermeabilização da cobertura (1, 2/14)."),
            payment(d(2023, 7), 42_806, 202307, 202308, note = "Impermeabilização da cobertura (3, 4/14)."),
            payment(d(2023, 9), 21_403, 202309, 202309, note = "Impermeabilização da cobertura (5/14)."),
            payment(d(2023, 10), 21_403, 202310, 202310, note = "Impermeabilização da cobertura (6/14)."),
            payment(d(2023, 11), 21_403, 202311, 202312, note = "Impermeabilização da cobertura (7/14)."),
        )
        assertEquals(5_531L, ExtrasCalculator.monthlyBase(2023, all))
        assertEquals(106_357L, ExtrasCalculator.extrasByYear(all)[2023])
        val top = ExtrasCalculator.topExpensesByYear(all)[2023].orEmpty()
        assertEquals(1, top.size)
        assertEquals("Impermeabilização da cobertura", top[0].name)
        assertEquals(106_357L, top[0].amountCents)
    }

    @Test
    fun explicitExtrasOverrideTheCalculation() {
        val all = base2026 + listOf(
            payment(d(2026, 1), 14_080, 202601, 202601, note = "Desvio", extrasCents = 5_000),
        )
        assertEquals(5_000L, ExtrasCalculator.extrasByYear(all)[2026])
    }

    @Test
    fun explicitExtrasWithoutNoteDoNotChangeTheInferredBase() {
        val all = base2026 + listOf(
            payment(d(2026, 1), 14_080, 202601, 202601, note = "Desvio do orçamento"),
            payment(d(2026, 2), 27_739, 202602, 202605, note = "Seguro comum"),
            payment(d(2026, 12), 10_000, 202612, 202612, note = "", extrasCents = 2_000),
        )
        assertEquals(6_545L, ExtrasCalculator.monthlyBase(2026, all))
        assertEquals(11_094L, ExtrasCalculator.extrasByYear(all)[2026])
    }

    @Test
    fun unpaidPaymentsAndOtherKindsAreIgnored() {
        val all = base2026 + listOf(
            payment(d(2026, 1), 14_080, 202601, 202601, note = "Desvio", paid = false),
        )
        assertEquals(emptyMap<Int, Long>(), ExtrasCalculator.extrasByYear(all))
    }

    @Test
    fun topExpensesShowsTwoLargestOfTheYear() {
        // Dados reais de 2026: compensação (220,93), desvio (75,35) e seguro (15,59).
        val all = base2026 + listOf(
            payment(d(2026, 1, 8), 28_638, 202512, 202512, note = "Compensação luz da garagem."),
            payment(d(2026, 1, 25), 14_080, 202601, 202601, note = "Desvio do orçamento"),
            payment(d(2026, 2, 20), 27_739, 202602, 202605, note = "Seguro comum"),
        )
        val top = ExtrasCalculator.topExpensesByYear(all)[2026].orEmpty()
        assertEquals(listOf("Compensação luz da garagem", "Desvio do orçamento"), top.map { it.name })
        assertEquals(listOf(22_093L, 7_535L), top.map { it.amountCents })
    }

    @Test
    fun legacyMultilineNoteSplitsInsuranceUsingOtherInstallments() {
        // Caso real de 18/3/2024: Impermeabilização (11/14) + Seguro da garagem.
        // As outras prestações (12,13,14/14) valem 158,72 € cada; o seguro é o resto.
        val base2024 = listOf(
            payment(d(2024, 7), 6_169, 202407, 202407),
            payment(d(2024, 8), 12_338, 202408, 202409),
        )
        val all = base2024 + listOf(
            payment(
                d(2024, 3, 18), 23_438, 202403, 202403,
                note = "Impermeabilização da cobertura (11/14).\nSeguro da garagem.",
            ),
            payment(d(2024, 4), 22_041, 202404, 202404, note = "Impermeabilização da cobertura (12/14)."),
            payment(d(2024, 5), 22_041, 202405, 202405, note = "Impermeabilização da cobertura (13/14)."),
            payment(d(2024, 6), 22_041, 202406, 202406, note = "Impermeabilização da cobertura (14/14)."),
        )
        val items = ExtrasCalculator.itemsFor(all[2], all)
        assertEquals(
            listOf(ExtraItem("Impermeabilização da cobertura (11/14)", 15_872), ExtraItem("Seguro da garagem", 1_397)),
            items,
        )
        val top = ExtrasCalculator.topExpensesByYear(all)[2024].orEmpty()
        assertEquals(listOf("Impermeabilização da cobertura", "Seguro da garagem"), top.map { it.name })
        assertEquals(listOf(63_488L, 1_397L), top.map { it.amountCents })
    }

    @Test
    fun explicitExtraItemsAreUsedDirectly() {
        val all = listOf(
            payment(d(2024, 7), 6_169, 202407, 202407),
            payment(
                d(2024, 3, 18), 23_438, 202403, 202403, note = "nota antiga",
                items = listOf(
                    ExtraItem("Impermeabilização da cobertura (11/14)", 15_872),
                    ExtraItem("Seguro da garagem", 1_397),
                ),
            ),
        )
        assertEquals(17_269L, ExtrasCalculator.extrasByYear(all)[2024])
        val top = ExtrasCalculator.topExpensesByYear(all)[2024].orEmpty()
        assertEquals(listOf("Impermeabilização da cobertura", "Seguro da garagem"), top.map { it.name })
        assertEquals(listOf(15_872L, 1_397L), top.map { it.amountCents })
    }

    @Test
    fun explicitExtrasWithoutNoteShowsAsOutrosExtras() {
        val all = base2026 + payment(d(2026, 12), 10_000, 202612, 202612, note = "", extrasCents = 2_000)
        val top = ExtrasCalculator.topExpensesByYear(all)[2026].orEmpty()
        assertEquals("Outros extras", top.single().name)
        assertEquals(2_000L, top.single().amountCents)
    }
}
