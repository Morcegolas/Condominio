package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.condominio.app.data.model.Payment

class CoverageTest {

    private fun payment(from: Int, to: Int, paid: Boolean = true) = Payment(
        amountCents = 10_000,
        paid = paid,
        monthFrom = from,
        monthTo = to,
    )

    @Test
    fun coversMonthsAcrossYears() {
        val coverage = coverageForYear(listOf(payment(202512, 202601)), 2026)
        assertEquals(1, coverage.first { it.month == 1 }.count)
        assertEquals(0, coverage.first { it.month == 2 }.count)
    }

    @Test
    fun flagsDuplicateMonths() {
        val coverage = coverageForYear(
            listOf(payment(202601, 202602), payment(202602, 202602)),
            2026,
        )
        assertEquals(1, coverage.first { it.month == 1 }.count)
        assertEquals(2, coverage.first { it.month == 2 }.count)
        assertEquals(CoverageStatus.DUPLICATE, coverage.first { it.month == 2 }.status)
    }

    @Test
    fun unpaidDoesNotCount() {
        val coverage = coverageForYear(listOf(payment(202601, 202601, paid = false)), 2026)
        assertEquals(0, coverage.first { it.month == 1 }.count)
        assertEquals(CoverageStatus.NONE, coverage.first { it.month == 1 }.status)
    }

    @Test
    fun ignoresOtherYears() {
        val coverage = coverageForYear(listOf(payment(202701, 202701)), 2026)
        assertEquals(0, coverage.sumOf { it.count })
    }
}
