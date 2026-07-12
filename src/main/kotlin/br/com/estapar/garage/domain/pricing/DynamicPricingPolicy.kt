package br.com.estapar.garage.domain.pricing

import java.math.BigDecimal
import java.math.RoundingMode
import org.springframework.stereotype.Component

@Component
class DynamicPricingPolicy {
    fun calculateHourlyPrice(basePrice: BigDecimal, currentOccupancy: Int, maxCapacity: Int): BigDecimal {
        val occupancyRate = currentOccupancy.toBigDecimal()
            .divide(maxCapacity.toBigDecimal(), 4, RoundingMode.HALF_UP)

        val multiplier = when {
            occupancyRate < BigDecimal("0.25") -> BigDecimal("0.90")
            occupancyRate <= BigDecimal("0.50") -> BigDecimal("1.00")
            occupancyRate <= BigDecimal("0.75") -> BigDecimal("1.10")
            else -> BigDecimal("1.25")
        }

        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP)
    }
}
