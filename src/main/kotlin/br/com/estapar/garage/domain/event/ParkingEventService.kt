package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import br.com.estapar.garage.domain.exception.ActiveStayNotFoundException
import br.com.estapar.garage.domain.exception.MissingEventDataException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.garage.domain.exception.ParkingSpotUnavailableException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.VehicleStayEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.persistence.repository.VehicleStayRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ParkingEventService(
    private val parkingSpotRepository: ParkingSpotRepository,
    private val sectorRepository: SectorRepository,
    private val vehicleStayRepository: VehicleStayRepository
) {
    @Transactional
    fun handle(request: WebhookEventRequest) {
        when (request.eventType) {
            WebhookEventType.ENTRY -> handleEntry(request)
            WebhookEventType.PARKED -> handleParked(request)
            WebhookEventType.EXIT -> handleExit(request)
        }
    }

    private fun handleEntry(request: WebhookEventRequest) {
        if (vehicleStayRepository.existsByLicensePlateAndStatus(request.licensePlate, VehicleStayStatus.ACTIVE)) {
            return
        }

        val entryTime = request.entryTime ?: throw MissingEventDataException("entry_time")
        val parkingSpot = parkingSpotRepository.findFirstByOccupiedFalseOrderByIdAsc()
            ?: throw ParkingLotFullException()
        val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorCode)
            ?: throw SectorNotFoundException(parkingSpot.sectorCode)

        parkingSpot.occupied = true
        sector.currentOccupancy += 1

        vehicleStayRepository.save(
            VehicleStayEntity(
                licensePlate = request.licensePlate,
                sectorCode = sector.code,
                parkingSpotId = parkingSpot.id,
                entryTime = entryTime,
                hourlyPrice = sector.basePrice
            )
        )
    }

    private fun handleParked(request: WebhookEventRequest) {
        val stay = findActiveStay(request.licensePlate)
        val latitude = request.lat ?: throw MissingEventDataException("lat")
        val longitude = request.lng ?: throw MissingEventDataException("lng")
        val actualSpot = parkingSpotRepository.findByLatitudeAndLongitude(latitude, longitude)
            ?: throw ParkingSpotNotFoundException()

        if (stay.parkingSpotId == actualSpot.id) {
            return
        }

        if (actualSpot.occupied) {
            throw ParkingSpotUnavailableException()
        }

        val reservedSpot = parkingSpotRepository.findByIdOrNull(stay.parkingSpotId)
            ?: throw ParkingSpotNotFoundException()

        releaseSpot(reservedSpot)
        occupySpot(actualSpot)

        val sector = sectorRepository.findByIdOrNull(actualSpot.sectorCode)
            ?: throw SectorNotFoundException(actualSpot.sectorCode)

        stay.parkingSpotId = actualSpot.id
        stay.sectorCode = actualSpot.sectorCode
        stay.hourlyPrice = sector.basePrice
    }

    private fun handleExit(request: WebhookEventRequest) {
        val stay = findActiveStay(request.licensePlate)
        val exitTime = request.exitTime ?: throw MissingEventDataException("exit_time")
        val parkingSpot = parkingSpotRepository.findByIdOrNull(stay.parkingSpotId)
            ?: throw ParkingSpotNotFoundException()

        releaseSpot(parkingSpot)

        stay.exitTime = exitTime
        stay.status = VehicleStayStatus.FINISHED
    }

    private fun findActiveStay(licensePlate: String): VehicleStayEntity =
        vehicleStayRepository.findFirstByLicensePlateAndStatusOrderByEntryTimeDesc(
            licensePlate,
            VehicleStayStatus.ACTIVE
        ) ?: throw ActiveStayNotFoundException(licensePlate)

    private fun occupySpot(parkingSpot: ParkingSpotEntity) {
        val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorCode)
            ?: throw SectorNotFoundException(parkingSpot.sectorCode)

        parkingSpot.occupied = true
        sector.currentOccupancy += 1
    }

    private fun releaseSpot(parkingSpot: ParkingSpotEntity) {
        if (!parkingSpot.occupied) {
            return
        }

        val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorCode)
            ?: throw SectorNotFoundException(parkingSpot.sectorCode)

        parkingSpot.occupied = false
        sector.currentOccupancy = (sector.currentOccupancy - 1).coerceAtLeast(0)
    }
}
