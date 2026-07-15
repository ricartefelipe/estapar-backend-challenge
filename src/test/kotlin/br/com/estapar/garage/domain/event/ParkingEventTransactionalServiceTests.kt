package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import br.com.estapar.garage.domain.exception.GarageClosedException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.operation.SectorOperatingHoursPolicy
import br.com.estapar.garage.domain.pricing.DynamicPricingPolicy
import br.com.estapar.garage.domain.pricing.StayBillingService
import br.com.estapar.garage.persistence.entity.GarageEntity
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ParkingEventTransactionalServiceTests {
    private val garageRepository = mock(GarageRepository::class.java)
    private val parkingSpotRepository = mock(ParkingSpotRepository::class.java)
    private val sectorRepository = mock(SectorRepository::class.java)
    private val vehicleRepository = mock(VehicleRepository::class.java)
    private val vehicleStayRepository = mock(VehicleStayRepository::class.java)

    private val service = ParkingEventTransactionalService(
        garageRepository = garageRepository,
        parkingSpotRepository = parkingSpotRepository,
        sectorRepository = sectorRepository,
        vehicleRepository = vehicleRepository,
        vehicleStayRepository = vehicleStayRepository,
        dynamicPricingPolicy = DynamicPricingPolicy(),
        stayBillingService = StayBillingService(),
        operatingHoursPolicy = SectorOperatingHoursPolicy(),
        garageCode = "GARAGE-1"
    )

    private val garage = GarageEntity(id = 1L, code = "GARAGE-1", name = "Garage")
    private val sector = SectorEntity(
        id = 10L,
        garageId = 1L,
        code = "A",
        basePrice = BigDecimal("10.00"),
        maxCapacity = 2,
        currentOccupancy = 0,
        openHour = LocalTime.MIDNIGHT,
        closeHour = LocalTime.MIDNIGHT,
        durationLimitMinutes = 60
    )
    private val spot = ParkingSpotEntity(
        id = 100L,
        sectorId = 10L,
        latitude = BigDecimal("-23.5616840"),
        longitude = BigDecimal("-46.6559810")
    )

    @BeforeEach
    fun setUp() {
        `when`(garageRepository.findByCodeForUpdate("GARAGE-1")).thenReturn(garage)
        `when`(sectorRepository.findById(10L)).thenReturn(Optional.of(sector))
    }

    @Test
    fun `entry reserves a spot freezes price and stores expected exit`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.existsByVehicleIdAndStatus(200L, VehicleStayStatus.ACTIVE)).thenReturn(false)
        `when`(parkingSpotRepository.findAllAvailableForUpdate(1L)).thenReturn(listOf(spot))

        service.handle(entryEvent())

        val captor = ArgumentCaptor.forClass(VehicleStayEntity::class.java)
        verify(vehicleStayRepository).save(captor.capture())
        val stay = captor.value

        assertTrue(spot.occupied)
        assertEquals(1, sector.currentOccupancy)
        assertEquals(BigDecimal("9.00"), stay.hourlyPrice)
        assertEquals(Instant.parse("2025-01-01T13:00:00Z"), stay.expectedExitTime)
        assertEquals(100L, stay.parkingSpotId)
    }

    @Test
    fun `duplicate entry is idempotent`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.existsByVehicleIdAndStatus(200L, VehicleStayStatus.ACTIVE)).thenReturn(true)

        service.handle(entryEvent())

        verify(parkingSpotRepository, never()).findAllAvailableForUpdate(1L)
    }

    @Test
    fun `entry rejects an available spot when its sector is closed`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        sector.openHour = LocalTime.of(8, 0)
        sector.closeHour = LocalTime.of(10, 0)
        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.existsByVehicleIdAndStatus(200L, VehicleStayStatus.ACTIVE)).thenReturn(false)
        `when`(parkingSpotRepository.findAllAvailableForUpdate(1L)).thenReturn(listOf(spot))

        assertFailsWith<GarageClosedException> {
            service.handle(entryEvent())
        }
    }

    @Test
    fun `entry fails when all spots are occupied`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.existsByVehicleIdAndStatus(200L, VehicleStayStatus.ACTIVE)).thenReturn(false)
        `when`(parkingSpotRepository.findAllAvailableForUpdate(1L)).thenReturn(emptyList())

        assertFailsWith<ParkingLotFullException> {
            service.handle(entryEvent())
        }
    }

    @Test
    fun `parked relocates stay without recalculating entry price`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        val reservedSector = sector.apply { currentOccupancy = 1 }
        val actualSector = SectorEntity(
            id = 11L,
            garageId = 1L,
            code = "B",
            basePrice = BigDecimal("50.00"),
            maxCapacity = 5,
            currentOccupancy = 0,
            openHour = LocalTime.MIDNIGHT,
            closeHour = LocalTime.MIDNIGHT,
            durationLimitMinutes = 120
        )
        val reservedSpot = spot.apply { occupied = true }
        val actualSpot = ParkingSpotEntity(
            id = 101L,
            sectorId = 11L,
            latitude = BigDecimal("-23.5616850"),
            longitude = BigDecimal("-46.6559820")
        )
        val stay = VehicleStayEntity(
            id = 300L,
            vehicleId = 200L,
            sectorId = 10L,
            parkingSpotId = 100L,
            entryTime = Instant.parse("2025-01-01T12:00:00Z"),
            expectedExitTime = Instant.parse("2025-01-01T13:00:00Z"),
            hourlyPrice = BigDecimal("9.00")
        )

        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.findActiveForUpdate(200L, VehicleStayStatus.ACTIVE)).thenReturn(listOf(stay))
        `when`(parkingSpotRepository.findByLatitudeAndLongitude(actualSpot.latitude, actualSpot.longitude)).thenReturn(actualSpot)
        `when`(parkingSpotRepository.findById(100L)).thenReturn(Optional.of(reservedSpot))
        `when`(sectorRepository.findById(11L)).thenReturn(Optional.of(actualSector))
        `when`(sectorRepository.findById(10L)).thenReturn(Optional.of(reservedSector))

        service.handle(
            WebhookEventRequest(
                licensePlate = "zul0001",
                eventType = WebhookEventType.PARKED,
                lat = actualSpot.latitude,
                lng = actualSpot.longitude
            )
        )

        assertFalse(reservedSpot.occupied)
        assertTrue(actualSpot.occupied)
        assertEquals(0, reservedSector.currentOccupancy)
        assertEquals(1, actualSector.currentOccupancy)
        assertEquals(101L, stay.parkingSpotId)
        assertEquals(11L, stay.sectorId)
        assertEquals(BigDecimal("9.00"), stay.hourlyPrice)
        assertEquals(Instant.parse("2025-01-01T14:00:00Z"), stay.expectedExitTime)
    }

    @Test
    fun `exit releases spot calculates amount and marks duration limit violation`() {
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        val occupiedSpot = spot.apply { occupied = true }
        sector.currentOccupancy = 1
        val stay = VehicleStayEntity(
            id = 300L,
            vehicleId = 200L,
            sectorId = 10L,
            parkingSpotId = 100L,
            entryTime = Instant.parse("2025-01-01T12:00:00Z"),
            expectedExitTime = Instant.parse("2025-01-01T13:00:00Z"),
            hourlyPrice = BigDecimal("9.00")
        )

        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.findActiveForUpdate(200L, VehicleStayStatus.ACTIVE)).thenReturn(listOf(stay))
        `when`(parkingSpotRepository.findById(100L)).thenReturn(Optional.of(occupiedSpot))

        service.handle(
            WebhookEventRequest(
                licensePlate = "ZUL0001",
                eventType = WebhookEventType.EXIT,
                exitTime = Instant.parse("2025-01-01T13:00:01Z")
            )
        )

        assertFalse(occupiedSpot.occupied)
        assertEquals(0, sector.currentOccupancy)
        assertEquals(BigDecimal("18.00"), stay.totalAmount)
        assertTrue(stay.durationLimitExceeded)
        assertEquals(VehicleStayStatus.FINISHED, stay.status)
    }

    @Test
    fun `repeated exit with the same timestamp is idempotent`() {
        val exitTime = Instant.parse("2025-01-01T13:00:00Z")
        val vehicle = VehicleEntity(id = 200L, licensePlate = "ZUL0001")
        val finishedStay = VehicleStayEntity(
            id = 300L,
            vehicleId = 200L,
            sectorId = 10L,
            parkingSpotId = 100L,
            entryTime = Instant.parse("2025-01-01T12:00:00Z"),
            expectedExitTime = exitTime,
            exitTime = exitTime,
            hourlyPrice = BigDecimal("9.00"),
            totalAmount = BigDecimal("9.00"),
            status = VehicleStayStatus.FINISHED
        )

        `when`(vehicleRepository.findByLicensePlate("ZUL0001")).thenReturn(vehicle)
        `when`(vehicleStayRepository.findActiveForUpdate(200L, VehicleStayStatus.ACTIVE)).thenReturn(emptyList())
        `when`(vehicleStayRepository.findFirstByVehicleIdOrderByEntryTimeDesc(200L)).thenReturn(finishedStay)

        service.handle(
            WebhookEventRequest(
                licensePlate = "ZUL0001",
                eventType = WebhookEventType.EXIT,
                exitTime = exitTime
            )
        )

        verify(parkingSpotRepository, never()).findById(100L)
    }

    private fun entryEvent() = WebhookEventRequest(
        licensePlate = "zul0001",
        eventType = WebhookEventType.ENTRY,
        entryTime = Instant.parse("2025-01-01T12:00:00Z")
    )
}
