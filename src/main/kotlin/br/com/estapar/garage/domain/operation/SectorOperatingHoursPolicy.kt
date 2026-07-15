package br.com.estapar.garage.domain.operation

import org.springframework.stereotype.Component
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@Component
class SectorOperatingHoursPolicy {
    fun isOpen(
        instant: Instant,
        openHour: LocalTime,
        closeHour: LocalTime,
        zoneId: ZoneId = ZoneOffset.UTC
    ): Boolean {
        if (openHour == closeHour) {
            return true
        }

        val localTime = instant.atZone(zoneId).toLocalTime()

        return if (openHour.isBefore(closeHour)) {
            !localTime.isBefore(openHour) && localTime.isBefore(closeHour)
        } else {
            !localTime.isBefore(openHour) || localTime.isBefore(closeHour)
        }
    }
}
