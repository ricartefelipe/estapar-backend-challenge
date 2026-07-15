package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidGarageConfigurationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import java.math.BigDecimal

class DynamicPricingPolicyTests {
    private val pricingPolicy = DynamicPricingPolicy()

    @Test
    fun `applies ten percent discount below twenty five percent`() {
        assertEquals(BigDecimal("36.45"), price(24, 100))
    }

    @Test
    fun `keeps base price at exactly twenty five percent`() {
        assertEquals(BigDecimal("40.50"), price(25, 100))
    }

    @Test
    fun `keeps base price at exactly fifty percent`() {
        assertEquals(BigDecimal("40.50"), price(50, 100))
    }

    @Test
    fun `applies ten percent increase immediately above fifty percent`() {
        assertEquals(BigDecimal("44.55"), price(51, 100))
    }

    @Test
    fun `applies ten percent increase at exactly seventy five percent`() {
        assertEquals(BigDecimal("44.55"), price(75, 100))
    }

    @Test
    fun `applies twenty five percent increase immediately above seventy five percent`() {
        assertEquals(BigDecimal("50.63"), price(76, 100))
    }

    @Test
    fun `rejects invalid capacity`() {
        assertFailsWith<InvalidGarageConfigurationException> {
            pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), 0, 0)
        }
    }

    private fun price(occupancy: Int, capacity: Int): BigDecimal =
        pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), occupancy, capacity)
}
