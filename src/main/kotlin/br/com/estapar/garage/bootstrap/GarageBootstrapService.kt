package br.com.estapar.garage.bootstrap

import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.simulator.client.GarageSimulatorClient
import br.com.estapar.garage.simulator.dto.GarageSectorResponse
import br.com.estapar.garage.simulator.dto.GarageSpotResponse
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class GarageBootstrapService(
    private val garageSimulatorClient: GarageSimulatorClient,
    private val sectorRepository: SectorRepository,
    private val parkingSpotRepository: ParkingSpotRepository
) {
    @Transactional
    fun loadGarageConfiguration() {
        val configuration = garageSimulatorClient.getGarage()

        configuration.garage.forEach(::upsertSector)
        configuration.spots.forEach(::upsertParkingSpot)
    }

    private fun upsertSector(sector: GarageSectorResponse) {
        val entity = sectorRepository.findByIdOrNull(sector.sector)

        if (entity == null) {
            sectorRepository.save(
                SectorEntity(
                    code = sector.sector,
                    basePrice = sector.basePrice,
                    maxCapacity = sector.maxCapacity
                )
            )
            return
        }

        entity.basePrice = sector.basePrice
        entity.maxCapacity = sector.maxCapacity
    }

    private fun upsertParkingSpot(spot: GarageSpotResponse) {
        val entity = parkingSpotRepository.findByIdOrNull(spot.id)

        if (entity == null) {
            parkingSpotRepository.save(
                ParkingSpotEntity(
                    id = spot.id,
                    sectorCode = spot.sector,
                    latitude = spot.latitude,
                    longitude = spot.longitude
                )
            )
            return
        }

        entity.sectorCode = spot.sector
        entity.latitude = spot.latitude
        entity.longitude = spot.longitude
    }
}
