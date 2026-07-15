package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import java.math.BigDecimal
import java.time.Instant

class StayBillingServiceTests {
    private val stayBillingService = StayBillingService()
    private val entryTime = Instant.parse("2025-01-01T12:00:00Z")

    @Test
    fun `returns zero at exactly thirty minutes`() {
        assertEquals(BigDecimal("0.00"), amountAt("2025-01-01T12:30:00Z"))
    }

    @Test
    fun `charges first hour one nanosecond after free period`() {
        val exitTime = Instant.parse("2025-01-01T12:30:00.000000001Z")
        val amount = stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))
        assertEquals(BigDecimal("10.00"), amount)
    }

    @Test
    fun `charges first hour one second after free period`() {
        assertEquals(BigDecimal("10.00"), amountAt("2025-01-01T12:30:01Z"))
    }

    @Test
    fun `charges one hour at exactly sixty minutes`() {
        assertEquals(BigDecimal("10.00"), amountAt("2025-01-01T13:00:00Z"))
    }

    @Test
    fun `rounds to two hours one second after first hour`() {
        assertEquals(BigDecimal("20.00"), amountAt("2025-01-01T13:00:01Z"))
    }

    @Test
    fun `charges for a sub second fraction beyond the hour`() {
        val exitTime = Instant.parse("2025-01-01T13:00:00.001Z")
        val amount = stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))
        assertEquals(BigDecimal("20.00"), amount)
    }

    @Test
    fun `rejects exit before entry`() {
        assertFailsWith<InvalidStayPeriodException> {
            amountAt("2025-01-01T11:59:59Z")
        }
    }

    private fun amountAt(exit: String): BigDecimal =
        stayBillingService.calculateAmount(entryTime, Instant.parse(exit), BigDecimal("10.00"))
}
