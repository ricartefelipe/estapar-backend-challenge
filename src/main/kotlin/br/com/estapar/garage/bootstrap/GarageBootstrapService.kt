package br.com.estapar.garage.bootstrap

import br.com.estapar.garage.domain.exception.InvalidGarageConfigurationException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.persistence.entity.GarageEntity
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.simulator.client.GarageSimulatorClient
import br.com.estapar.garage.simulator.dto.GarageSectorResponse
import br.com.estapar.garage.simulator.dto.GarageSpotResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.Locale

@Service
class GarageBootstrapService(
    private val garageSimulatorClient: GarageSimulatorClient,
    private val garageRepository: GarageRepository,
    private val sectorRepository: SectorRepository,
    private val parkingSpotRepository: ParkingSpotRepository,
    @Value("\${parking.garage-code:GARAGE-1}") private val garageCode: String
) {
    @Transactional
    fun loadGarageConfiguration() {
        val configuration = garageSimulatorClient.getGarage()
        val garage = garageRepository.findByCode(garageCode)
            ?: garageRepository.saveAndFlush(
                GarageEntity(code = garageCode, name = "Estapar Garage")
            )
        val garageId = checkNotNull(garage.id)

        configuration.garage.forEach { upsertSector(garageId, it) }
        configuration.spots.forEach { upsertParkingSpot(garageId, it) }
        reconcileSectorOccupancy(garageId)
    }

    private fun upsertSector(garageId: Long, sector: GarageSectorResponse) {
        validateSector(sector)
        val sectorCode = sector.sector.trim().uppercase(Locale.ROOT)
        val entity = sectorRepository.findByGarageIdAndCode(garageId, sectorCode)

        if (entity == null) {
            sectorRepository.save(
                SectorEntity(
                    garageId = garageId,
                    code = sectorCode,
                    basePrice = sector.basePrice,
                    maxCapacity = sector.maxCapacity,
                    openHour = sector.openHour,
                    closeHour = sector.closeHour,
                    durationLimitMinutes = sector.durationLimitMinutes
                )
            )
            return
        }

        entity.basePrice = sector.basePrice
        entity.maxCapacity = sector.maxCapacity
        entity.openHour = sector.openHour
        entity.closeHour = sector.closeHour
        entity.durationLimitMinutes = sector.durationLimitMinutes
    }

    private fun upsertParkingSpot(garageId: Long, spot: GarageSpotResponse) {
        val sectorCode = spot.sector.trim().uppercase(Locale.ROOT)
        val sector = sectorRepository.findByGarageIdAndCode(garageId, sectorCode)
            ?: throw SectorNotFoundException(sectorCode)
        val sectorId = checkNotNull(sector.id)
        val entity = parkingSpotRepository.findByIdOrNull(spot.id)

        if (entity == null) {
            parkingSpotRepository.save(
                ParkingSpotEntity(
                    id = spot.id,
                    sectorId = sectorId,
                    latitude = spot.latitude,
                    longitude = spot.longitude,
                    occupied = spot.occupied
                )
            )
            return
        }

        entity.sectorId = sectorId
        entity.latitude = spot.latitude
        entity.longitude = spot.longitude
        entity.occupied = spot.occupied
    }

    private fun reconcileSectorOccupancy(garageId: Long) {
        sectorRepository.findAllByGarageIdOrderByCodeAsc(garageId).forEach { sector ->
            val sectorId = checkNotNull(sector.id)
            val configuredSpots = parkingSpotRepository.countBySectorId(sectorId).toInt()
            val occupiedSpots = parkingSpotRepository.countBySectorIdAndOccupiedTrue(sectorId).toInt()

            if (configuredSpots > sector.maxCapacity || occupiedSpots > sector.maxCapacity) {
                throw InvalidGarageConfigurationException(
                    "Sector ${sector.code} contains more spots than its max capacity"
                )
            }

            sector.currentOccupancy = occupiedSpots
        }
    }

    private fun validateSector(sector: GarageSectorResponse) {
        if (sector.sector.isBlank()) {
            throw InvalidGarageConfigurationException("Sector code must not be blank")
        }
        if (sector.maxCapacity <= 0) {
            throw InvalidGarageConfigurationException("Sector max capacity must be greater than zero")
        }
        if (sector.durationLimitMinutes <= 0) {
            throw InvalidGarageConfigurationException("Sector duration limit must be greater than zero")
        }
        if (sector.basePrice.signum() < 0) {
            throw InvalidGarageConfigurationException("Sector base price must not be negative")
        }
    }
}
