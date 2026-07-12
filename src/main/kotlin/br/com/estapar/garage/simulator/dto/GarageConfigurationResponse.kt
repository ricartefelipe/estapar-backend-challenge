package br.com.estapar.garage.simulator.dto

data class GarageConfigurationResponse(
    val garage: List<GarageSectorResponse>,
    val spots: List<GarageSpotResponse>
)