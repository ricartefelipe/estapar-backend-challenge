package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import br.com.estapar.garage.domain.exception.ActiveStayNotFoundException
import br.com.estapar.garage.domain.exception.MissingEventDataException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.garage.domain.exception.ParkingSpotUnavailableException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.domain.pricing.DynamicPricingPolicy
import br.com.estapar.garage.domain.pricing.StayBillingService
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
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
    private val vehicleStayRepository: VehicleStayRepository,
    private val dynamicPricingPolicy: DynamicPricingPolicy,
    private val stayBillingService: StayBillingService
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
        val (parkingSpot, sector) = findAvailableSpot()
        val hourlyPrice = dynamicPricingPolicy.calculateHourlyPrice(
            sector.basePrice,
            sector.currentOccupancy,
            sector.maxCapacity
        )

        occupySpot(parkingSpot, sector)

        vehicleStayRepository.save(
            VehicleStayEntity(
                licensePlate = request.licensePlate,
                sectorCode = sector.code,
                parkingSpotId = parkingSpot.id,
                entryTime = entryTime,
                hourlyPrice = hourlyPrice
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

        val actualSector = sectorRepository.findByIdOrNull(actualSpot.sectorCode)
            ?: throw SectorNotFoundException(actualSpot.sectorCode)
        val hourlyPrice = dynamicPricingPolicy.calculateHourlyPrice(
            actualSector.basePrice,
            actualSector.currentOccupancy,
            actualSector.maxCapacity
        )

        occupySpot(actualSpot, actualSector)

        stay.parkingSpotId = actualSpot.id
        stay.sectorCode = actualSpot.sectorCode
        stay.hourlyPrice = hourlyPrice
    }

    private fun handleExit(request: WebhookEventRequest) {
        val stay = findActiveStay(request.licensePlate)
        val exitTime = request.exitTime ?: throw MissingEventDataException("exit_time")
        val parkingSpot = parkingSpotRepository.findByIdOrNull(stay.parkingSpotId)
            ?: throw ParkingSpotNotFoundException()

        releaseSpot(parkingSpot)

        stay.exitTime = exitTime
        stay.totalAmount = stayBillingService.calculateAmount(stay.entryTime, exitTime, stay.hourlyPrice)
        stay.status = VehicleStayStatus.FINISHED
    }

    private fun findAvailableSpot(): Pair<ParkingSpotEntity, SectorEntity> =
        parkingSpotRepository.findAllByOccupiedFalseOrderByIdAsc()
            .firstNotNullOfOrNull { parkingSpot ->
                val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorCode)
                    ?: throw SectorNotFoundException(parkingSpot.sectorCode)

                if (sector.currentOccupancy < sector.maxCapacity) {
                    parkingSpot to sector
                } else {
                    null
                }
            } ?: throw ParkingLotFullException()

    private fun findActiveStay(licensePlate: String): VehicleStayEntity =
        vehicleStayRepository.findFirstByLicensePlateAndStatusOrderByEntryTimeDesc(
            licensePlate,
            VehicleStayStatus.ACTIVE
        ) ?: throw ActiveStayNotFoundException(licensePlate)

    private fun occupySpot(parkingSpot: ParkingSpotEntity, sector: SectorEntity) {
        if (sector.currentOccupancy >= sector.maxCapacity) {
            throw ParkingLotFullException()
        }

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
