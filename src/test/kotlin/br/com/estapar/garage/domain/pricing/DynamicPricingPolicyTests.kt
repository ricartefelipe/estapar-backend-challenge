package br.com.estapar.garage.domain.pricing

import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class DynamicPricingPolicyTests {
    private val pricingPolicy = DynamicPricingPolicy()

    @Test
    fun `applies ten percent discount when occupancy is below twenty five percent`() {
        val price = pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), 0, 10)

        assertEquals(BigDecimal("36.45"), price)
    }

    @Test
    fun `keeps base price when occupancy is up to fifty percent`() {
        val price = pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), 5, 10)

        assertEquals(BigDecimal("40.50"), price)
    }

    @Test
    fun `applies ten percent increase when occupancy is up to seventy five percent`() {
        val price = pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), 6, 10)

        assertEquals(BigDecimal("44.55"), price)
    }

    @Test
    fun `applies twenty five percent increase when occupancy is above seventy five percent`() {
        val price = pricingPolicy.calculateHourlyPrice(BigDecimal("40.50"), 8, 10)

        assertEquals(BigDecimal("50.63"), price)
    }
}
