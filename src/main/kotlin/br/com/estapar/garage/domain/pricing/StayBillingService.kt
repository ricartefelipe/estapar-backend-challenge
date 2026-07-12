package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import org.springframework.stereotype.Service

@Service
class StayBillingService {
    fun calculateAmount(entryTime: Instant, exitTime: Instant, hourlyPrice: BigDecimal): BigDecimal {
        if (exitTime.isBefore(entryTime)) {
            throw InvalidStayPeriodException()
        }

        val totalMinutes = Duration.between(entryTime, exitTime).toMinutes()

        if (totalMinutes <= FREE_MINUTES) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val billedHours = (totalMinutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR

        return hourlyPrice.multiply(BigDecimal.valueOf(billedHours)).setScale(2, RoundingMode.HALF_UP)
    }

    private companion object {
        const val FREE_MINUTES = 30L
        const val MINUTES_PER_HOUR = 60L
    }
}
