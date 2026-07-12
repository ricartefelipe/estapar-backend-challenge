package br.com.estapar.garage.simulator.client

import br.com.estapar.garage.simulator.dto.GarageConfigurationResponse
import br.com.estapar.garage.simulator.exception.GarageConfigurationUnavailableException
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class GarageSimulatorClient(
    restClientBuilder: RestClient.Builder,
    @Value("\${simulator.base-url}") baseUrl: String
) {
    private val restClient = restClientBuilder
        .baseUrl(baseUrl)
        .build()

    fun getGarage(): GarageConfigurationResponse = restClient
        .get()
        .uri("/garage")
        .retrieve()
        .body(GarageConfigurationResponse::class.java)
        ?: throw GarageConfigurationUnavailableException()
}
