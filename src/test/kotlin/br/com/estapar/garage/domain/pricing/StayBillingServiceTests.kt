package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class StayBillingServiceTests {
    private val stayBillingService = StayBillingService()

    @Test
    fun `returns zero when stay duration is thirty minutes`() {
        val entryTime = Instant.parse("2025-01-01T12:00:00Z")
        val exitTime = Instant.parse("2025-01-01T12:30:00Z")

        val amount = stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))

        assertEquals(BigDecimal("0.00"), amount)
    }

    @Test
    fun `charges one hour when stay duration exceeds free period`() {
        val entryTime = Instant.parse("2025-01-01T12:00:00Z")
        val exitTime = Instant.parse("2025-01-01T12:31:00Z")

        val amount = stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))

        assertEquals(BigDecimal("10.00"), amount)
    }

    @Test
    fun `rounds charged hours up`() {
        val entryTime = Instant.parse("2025-01-01T12:00:00Z")
        val exitTime = Instant.parse("2025-01-01T13:01:00Z")

        val amount = stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))

        assertEquals(BigDecimal("20.00"), amount)
    }

    @Test
    fun `rejects exit time before entry time`() {
        val entryTime = Instant.parse("2025-01-01T12:00:00Z")
        val exitTime = Instant.parse("2025-01-01T11:59:00Z")

        assertFailsWith<InvalidStayPeriodException> {
            stayBillingService.calculateAmount(entryTime, exitTime, BigDecimal("10.00"))
        }
    }
}
