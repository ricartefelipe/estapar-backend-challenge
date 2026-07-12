package br.com.estapar.garage.bootstrap

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component

@Component
@ConditionalOnProperty(
    prefix = "simulator",
    name = ["bootstrap-enabled"],
    havingValue = "true",
    matchIfMissing = true
)
class GarageBootstrapRunner(
    private val garageBootstrapService: GarageBootstrapService
) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        garageBootstrapService.loadGarageConfiguration()
    }
}
