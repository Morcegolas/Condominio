package pt.condominio.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MonthsTest {

    @Test
    fun monthsBetweenWithinYear() {
        assertEquals(listOf(202602, 202603, 202604, 202605), monthsBetween(202602, 202605))
    }

    @Test
    fun monthsBetweenAcrossYear() {
        assertEquals(listOf(202512, 202601), monthsBetween(202512, 202601))
    }

    @Test
    fun monthsBetweenInvalid() {
        assertTrue(monthsBetween(202605, 202602).isEmpty())
        assertTrue(monthsBetween(0, 0).isEmpty())
    }

    @Test
    fun rangeLabelWithinYear() {
        assertEquals("Fev–Mai", rangeLabel(202602, 202605))
    }

    @Test
    fun rangeLabelAcrossYear() {
        assertEquals("Dez 2025–Jan 2026", rangeLabel(202512, 202601))
    }

    @Test
    fun rangeLabelSingleMonth() {
        assertEquals("Março 2026", rangeLabel(202603, 202603))
    }
}
