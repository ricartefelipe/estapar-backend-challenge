package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidGarageConfigurationException
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.math.RoundingMode

@Component
class DynamicPricingPolicy {
    fun calculateHourlyPrice(basePrice: BigDecimal, currentOccupancy: Int, maxCapacity: Int): BigDecimal {
        if (maxCapacity <= 0) {
            throw InvalidGarageConfigurationException("Sector max capacity must be greater than zero")
        }
        if (currentOccupancy !in 0..maxCapacity) {
            throw InvalidGarageConfigurationException("Sector occupancy must be between zero and max capacity")
        }

        val occupancy = currentOccupancy.toLong()
        val capacity = maxCapacity.toLong()

        val multiplier = when {
            occupancy * 4 < capacity -> BigDecimal("0.90")
            occupancy * 2 <= capacity -> BigDecimal("1.00")
            occupancy * 4 <= capacity * 3 -> BigDecimal("1.10")
            else -> BigDecimal("1.25")
        }

        return basePrice.multiply(multiplier).setScale(2, RoundingMode.HALF_UP)
    }
}
