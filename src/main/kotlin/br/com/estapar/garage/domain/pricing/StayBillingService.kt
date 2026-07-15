package br.com.estapar.garage.domain.pricing

import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant

@Service
class StayBillingService {
    fun calculateAmount(entryTime: Instant, exitTime: Instant, hourlyPrice: BigDecimal): BigDecimal {
        val duration = Duration.between(entryTime, exitTime)
        if (duration.isNegative) {
            throw InvalidStayPeriodException()
        }

        if (duration <= FREE_DURATION) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val roundedSeconds = duration.seconds + if (duration.nano > 0) 1 else 0
        val billedHours = (roundedSeconds + SECONDS_PER_HOUR - 1) / SECONDS_PER_HOUR

        return hourlyPrice.multiply(BigDecimal.valueOf(billedHours)).setScale(2, RoundingMode.HALF_UP)
    }

    private companion object {
        val FREE_DURATION: Duration = Duration.ofMinutes(30)
        const val SECONDS_PER_HOUR = 3600L
    }
}
