package br.com.estapar.garage.simulator.dto

import com.fasterxml.jackson.annotation.JsonAlias
import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.annotation.JsonNaming
import java.math.BigDecimal
import java.time.LocalTime

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy::class)
data class GarageSectorResponse(
    val sector: String,
    @field:JsonAlias("basePrice", "base_price")
    val basePrice: BigDecimal,
    @field:JsonAlias("maxCapacity", "max_capacity")
    val maxCapacity: Int,
    @field:JsonFormat(pattern = "HH:mm")
    val openHour: LocalTime = LocalTime.MIDNIGHT,
    @field:JsonFormat(pattern = "HH:mm")
    val closeHour: LocalTime = LocalTime.MIDNIGHT,
    val durationLimitMinutes: Int = DEFAULT_DURATION_LIMIT_MINUTES
) {
    private companion object {
        const val DEFAULT_DURATION_LIMIT_MINUTES = 1440
    }
}
