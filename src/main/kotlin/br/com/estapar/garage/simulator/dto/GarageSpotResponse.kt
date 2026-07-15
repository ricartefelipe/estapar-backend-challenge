package br.com.estapar.garage.simulator.dto

import com.fasterxml.jackson.annotation.JsonAlias
import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.math.BigDecimal

@JsonIgnoreProperties(ignoreUnknown = true)
data class GarageSpotResponse(
    val id: Long,
    val sector: String,

    @field:JsonAlias("lat")
    val latitude: BigDecimal,

    @field:JsonAlias("lng")
    val longitude: BigDecimal,

    val occupied: Boolean = false
)
