package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import br.com.estapar.garage.domain.exception.ActiveStayNotFoundException
import br.com.estapar.garage.domain.exception.GarageClosedException
import br.com.estapar.garage.domain.exception.GarageNotFoundException
import br.com.estapar.garage.domain.exception.MissingEventDataException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.garage.domain.exception.ParkingSpotUnavailableException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.domain.operation.SectorOperatingHoursPolicy
import br.com.estapar.garage.domain.pricing.DynamicPricingPolicy
import br.com.estapar.garage.domain.pricing.StayBillingService
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.entity.VehicleEntity
import br.com.estapar.garage.persistence.entity.VehicleStayEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.persistence.repository.VehicleRepository
import br.com.estapar.garage.persistence.repository.VehicleStayRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Locale

@Service
class ParkingEventTransactionalService(
    private val garageRepository: GarageRepository,
    private val parkingSpotRepository: ParkingSpotRepository,
    private val sectorRepository: SectorRepository,
    private val vehicleRepository: VehicleRepository,
    private val vehicleStayRepository: VehicleStayRepository,
    private val dynamicPricingPolicy: DynamicPricingPolicy,
    private val stayBillingService: StayBillingService,
    private val operatingHoursPolicy: SectorOperatingHoursPolicy,
    @Value("\${parking.garage-code:GARAGE-1}") private val garageCode: String
) {
    @Transactional
    fun handle(request: WebhookEventRequest) {
        val garage = garageRepository.findByCodeForUpdate(garageCode)
            ?: throw GarageNotFoundException(garageCode)
        val garageId = checkNotNull(garage.id)
        val licensePlate = normalizeLicensePlate(request.licensePlate)

        when (request.eventType) {
            WebhookEventType.ENTRY -> handleEntry(request, licensePlate, garageId)
            WebhookEventType.PARKED -> handleParked(request, licensePlate, garageId)
            WebhookEventType.EXIT -> handleExit(request, licensePlate)
        }
    }

    private fun handleEntry(request: WebhookEventRequest, licensePlate: String, garageId: Long) {
        val entryTime = request.entryTime ?: throw MissingEventDataException("entry_time")
        val vehicle = findOrCreateVehicle(licensePlate)
        val vehicleId = checkNotNull(vehicle.id)

        if (vehicleStayRepository.existsByVehicleIdAndStatus(vehicleId, VehicleStayStatus.ACTIVE)) {
            return
        }

        val (parkingSpot, sector) = findAvailableSpot(garageId, entryTime)
        val hourlyPrice = dynamicPricingPolicy.calculateHourlyPrice(
            sector.basePrice,
            sector.currentOccupancy,
            sector.maxCapacity
        )

        occupySpot(parkingSpot, sector)

        vehicleStayRepository.save(
            VehicleStayEntity(
                vehicleId = vehicleId,
                sectorId = checkNotNull(sector.id),
                parkingSpotId = parkingSpot.id,
                entryTime = entryTime,
                expectedExitTime = entryTime.plus(sector.durationLimitMinutes.toLong(), ChronoUnit.MINUTES),
                hourlyPrice = hourlyPrice
            )
        )
    }

    private fun handleParked(request: WebhookEventRequest, licensePlate: String, garageId: Long) {
        val vehicle = vehicleRepository.findByLicensePlate(licensePlate)
            ?: throw ActiveStayNotFoundException(licensePlate)
        val stay = findActiveStay(checkNotNull(vehicle.id), licensePlate)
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

        val actualSector = sectorRepository.findByIdOrNull(actualSpot.sectorId)
            ?: throw SectorNotFoundException(actualSpot.sectorId.toString())

        if (actualSector.garageId != garageId) {
            throw ParkingSpotNotFoundException()
        }

        if (!operatingHoursPolicy.isOpen(stay.entryTime, actualSector.openHour, actualSector.closeHour)) {
            throw GarageClosedException()
        }

        val reservedSpot = parkingSpotRepository.findByIdOrNull(stay.parkingSpotId)
            ?: throw ParkingSpotNotFoundException()

        releaseSpot(reservedSpot)
        occupySpot(actualSpot, actualSector)

        stay.parkingSpotId = actualSpot.id
        stay.sectorId = checkNotNull(actualSector.id)
        stay.expectedExitTime = stay.entryTime.plus(
            actualSector.durationLimitMinutes.toLong(),
            ChronoUnit.MINUTES
        )
        // The hourly price is intentionally preserved: the challenge fixes it at ENTRY time.
    }

    private fun handleExit(request: WebhookEventRequest, licensePlate: String) {
        val exitTime = request.exitTime ?: throw MissingEventDataException("exit_time")
        val vehicle = vehicleRepository.findByLicensePlate(licensePlate)
            ?: throw ActiveStayNotFoundException(licensePlate)
        val vehicleId = checkNotNull(vehicle.id)
        val activeStay = vehicleStayRepository.findActiveForUpdate(vehicleId, VehicleStayStatus.ACTIVE).firstOrNull()

        if (activeStay == null) {
            val latestStay = vehicleStayRepository.findFirstByVehicleIdOrderByEntryTimeDesc(vehicleId)
            if (latestStay?.status == VehicleStayStatus.FINISHED && latestStay.exitTime == exitTime) {
                return
            }
            throw ActiveStayNotFoundException(licensePlate)
        }

        val parkingSpot = parkingSpotRepository.findByIdOrNull(activeStay.parkingSpotId)
            ?: throw ParkingSpotNotFoundException()

        val amount = stayBillingService.calculateAmount(activeStay.entryTime, exitTime, activeStay.hourlyPrice)
        releaseSpot(parkingSpot)

        activeStay.exitTime = exitTime
        activeStay.totalAmount = amount
        activeStay.durationLimitExceeded = exitTime.isAfter(activeStay.expectedExitTime)
        activeStay.status = VehicleStayStatus.FINISHED
    }

    private fun findAvailableSpot(garageId: Long, entryTime: Instant): Pair<ParkingSpotEntity, SectorEntity> {
        var foundClosedSectorWithCapacity = false

        parkingSpotRepository.findAllAvailableForUpdate(garageId).forEach { parkingSpot ->
            val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorId)
                ?: throw SectorNotFoundException(parkingSpot.sectorId.toString())

            if (sector.garageId != garageId || sector.currentOccupancy >= sector.maxCapacity) {
                return@forEach
            }

            if (!operatingHoursPolicy.isOpen(entryTime, sector.openHour, sector.closeHour)) {
                foundClosedSectorWithCapacity = true
                return@forEach
            }

            return parkingSpot to sector
        }

        if (foundClosedSectorWithCapacity) {
            throw GarageClosedException()
        }

        throw ParkingLotFullException()
    }

    private fun findOrCreateVehicle(licensePlate: String): VehicleEntity =
        vehicleRepository.findByLicensePlate(licensePlate)
            ?: vehicleRepository.saveAndFlush(VehicleEntity(licensePlate = licensePlate))

    private fun findActiveStay(vehicleId: Long, licensePlate: String): VehicleStayEntity =
        vehicleStayRepository.findActiveForUpdate(vehicleId, VehicleStayStatus.ACTIVE).firstOrNull()
            ?: throw ActiveStayNotFoundException(licensePlate)

    private fun occupySpot(parkingSpot: ParkingSpotEntity, sector: SectorEntity) {
        if (parkingSpot.occupied) {
            throw ParkingSpotUnavailableException()
        }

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

        val sector = sectorRepository.findByIdOrNull(parkingSpot.sectorId)
            ?: throw SectorNotFoundException(parkingSpot.sectorId.toString())

        parkingSpot.occupied = false
        sector.currentOccupancy = (sector.currentOccupancy - 1).coerceAtLeast(0)
    }

    private fun normalizeLicensePlate(licensePlate: String): String =
        licensePlate.trim().uppercase(Locale.ROOT)
}
