package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pt.condominio.app.data.model.KIND_LUZ
import pt.condominio.app.data.model.Payment
import java.time.LocalDate

class ReminderPlanTest {

    private fun payment(
        from: Int,
        to: Int,
        cents: Long,
        paid: Boolean = true,
        kind: Int = 0,
    ) = Payment(amountCents = cents, paid = paid, monthFrom = from, monthTo = to, kind = kind)

    /** Histórico normal: janeiro a outubro pagos. */
    private val paidJanToOct = (1..10).map { m ->
        payment(202600 + m, 202600 + m, 10_000, paid = true)
    }

    private val dec29 = LocalDate.of(2026, 12, 29)
    private val jan10 = LocalDate.of(2027, 1, 10)

    @Test
    fun pendingRegisteredMonthSaysPorPagarWithAmount() {
        val plan = reminderPlan(
            dec29,
            paidJanToOct + payment(202611, 202611, 6_545, paid = false),
        )
        assertEquals("Novembro está por pagar (65,45 €).", plan.message())
    }

    @Test
    fun unregisteredClosedMonthInvitesToRegister() {
        val plan = reminderPlan(dec29, paidJanToOct)
        assertEquals("Novembro ainda não tem pagamento registado.", plan.message())
    }

    @Test
    fun paidMonthIsNotMentioned() {
        val plan = reminderPlan(
            dec29,
            paidJanToOct + payment(202611, 202611, 6_545, paid = true),
        )
        assertNull(plan.message())
    }

    @Test
    fun twoPendingMonthsSumAmounts() {
        val plan = reminderPlan(
            jan10,
            paidJanToOct + listOf(
                payment(202611, 202611, 6_545, paid = false),
                payment(202612, 202612, 6_545, paid = false),
            ),
        )
        assertEquals("Novembro e Dezembro estão por pagar (130,90 €).", plan.message())
    }

    @Test
    fun onePendingPaymentCoveringTwoMonthsCountsOnce() {
        val plan = reminderPlan(
            jan10,
            paidJanToOct + payment(202611, 202612, 6_545, paid = false),
        )
        assertEquals("Novembro e Dezembro estão por pagar (65,45 €).", plan.message())
    }

    @Test
    fun pendingInCurrentMonthIsNotMentionedYet() {
        val plan = reminderPlan(
            dec29,
            paidJanToOct + payment(202612, 202612, 6_545, paid = false),
        )
        // Dezembro ainda não fechou: só fala de novembro (sem registo).
        assertEquals("Novembro ainda não tem pagamento registado.", plan.message())
        assertEquals(emptyList<Int>(), plan.pendingMonths)
    }

    @Test
    fun mixesPendingAndUnregisteredWithCorrectPlurals() {
        val plan = reminderPlan(
            jan10,
            paidJanToOct + payment(202611, 202611, 6_545, paid = false),
        )
        assertEquals(
            "Novembro está por pagar (65,45 €). Dezembro ainda não tem pagamento registado.",
            plan.message(),
        )

        // Dois meses sem registo → plural.
        val plan2 = reminderPlan(jan10, paidJanToOct)
        assertEquals("Novembro e Dezembro ainda não têm pagamento registado.", plan2.message())
    }

    @Test
    fun luzPaymentsAreIgnored() {
        val plan = reminderPlan(
            dec29,
            paidJanToOct + payment(202611, 202611, 5_000, paid = true, kind = KIND_LUZ),
        )
        assertEquals("Novembro ainda não tem pagamento registado.", plan.message())
    }
}
