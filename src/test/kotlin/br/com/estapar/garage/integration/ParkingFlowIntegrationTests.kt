package br.com.estapar.garage.integration

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import br.com.estapar.garage.domain.event.ParkingEventService
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.persistence.entity.GarageEntity
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.persistence.repository.VehicleRepository
import br.com.estapar.garage.persistence.repository.VehicleStayRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalTime
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@AutoConfigureMockMvc
class ParkingFlowIntegrationTests : MySqlIntegrationTest() {
    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Autowired
    private lateinit var parkingEventService: ParkingEventService

    @Autowired
    private lateinit var garageRepository: GarageRepository

    @Autowired
    private lateinit var sectorRepository: SectorRepository

    @Autowired
    private lateinit var parkingSpotRepository: ParkingSpotRepository

    @Autowired
    private lateinit var vehicleRepository: VehicleRepository

    @Autowired
    private lateinit var vehicleStayRepository: VehicleStayRepository

    private lateinit var sector: SectorEntity

    @BeforeEach
    fun setUp() {
        vehicleStayRepository.deleteAllInBatch()
        vehicleRepository.deleteAllInBatch()
        parkingSpotRepository.deleteAllInBatch()
        sectorRepository.deleteAllInBatch()
        garageRepository.deleteAllInBatch()

        val garage = garageRepository.saveAndFlush(
            GarageEntity(code = "GARAGE-1", name = "Integration Garage")
        )
        sector = sectorRepository.saveAndFlush(
            SectorEntity(
                garageId = checkNotNull(garage.id),
                code = "A",
                basePrice = BigDecimal("10.00"),
                maxCapacity = 2,
                openHour = LocalTime.MIDNIGHT,
                closeHour = LocalTime.MIDNIGHT,
                durationLimitMinutes = 60
            )
        )
        parkingSpotRepository.saveAllAndFlush(
            listOf(
                ParkingSpotEntity(
                    id = 1L,
                    sectorId = checkNotNull(sector.id),
                    latitude = BigDecimal("-23.5616840"),
                    longitude = BigDecimal("-46.6559810")
                ),
                ParkingSpotEntity(
                    id = 2L,
                    sectorId = checkNotNull(sector.id),
                    latitude = BigDecimal("-23.5616850"),
                    longitude = BigDecimal("-46.6559820")
                )
            )
        )
    }

    @Test
    fun `processes entry parked exit and revenue end to end`() {
        postEvent(
            mapOf(
                "license_plate" to "ZUL0001",
                "entry_time" to "2025-01-01T12:00:00.000Z",
                "event_type" to "ENTRY"
            )
        )
        postEvent(
            mapOf(
                "license_plate" to "ZUL0001",
                "lat" to -23.561684,
                "lng" to -46.655981,
                "event_type" to "PARKED"
            )
        )
        postEvent(
            mapOf(
                "license_plate" to "ZUL0001",
                "exit_time" to "2025-01-01T13:00:01.000Z",
                "event_type" to "EXIT"
            )
        )

        mockMvc.get("/revenue") {
            param("date", "2025-01-01")
            param("sector", "A")
        }
            .andExpect {
                status { isOk() }
                jsonPath("$.amount") { value(18.0) }
                jsonPath("$.currency") { value("BRL") }
            }

        val stay = vehicleStayRepository.findAll().single()
        assertEquals(VehicleStayStatus.FINISHED, stay.status)
        assertEquals(BigDecimal("18.00"), stay.totalAmount)
        assertTrue(stay.durationLimitExceeded)
        assertEquals(0, sectorRepository.findById(checkNotNull(sector.id)).orElseThrow().currentOccupancy)
        assertTrue(parkingSpotRepository.findAll().none { it.occupied })
    }

    @Test
    fun `duplicate entry creates only one active stay`() {
        val event = mapOf(
            "license_plate" to "ZUL0001",
            "entry_time" to "2025-01-01T12:00:00.000Z",
            "event_type" to "ENTRY"
        )

        postEvent(event)
        postEvent(event)

        assertEquals(1, vehicleStayRepository.findAll().count { it.status == VehicleStayStatus.ACTIVE })
        assertEquals(1, parkingSpotRepository.findAll().count { it.occupied })
    }

    @Test
    fun `returns bad request when entry time is missing`() {
        mockMvc.post("/webhook") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                mapOf(
                    "license_plate" to "ZUL0001",
                    "event_type" to "ENTRY"
                )
            )
        }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    fun `returns conflict when the parking lot is full`() {
        parkingSpotRepository.deleteById(2L)
        sector.maxCapacity = 1
        sectorRepository.saveAndFlush(sector)

        postEvent(
            mapOf(
                "license_plate" to "ZUL0001",
                "entry_time" to "2025-01-01T12:00:00.000Z",
                "event_type" to "ENTRY"
            )
        )

        mockMvc.post("/webhook") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                mapOf(
                    "license_plate" to "ZUL0002",
                    "entry_time" to "2025-01-01T12:01:00.000Z",
                    "event_type" to "ENTRY"
                )
            )
        }.andExpect {
            status { isConflict() }
        }
    }

    @Test
    fun `serializes simultaneous entries competing for the last spot`() {
        parkingSpotRepository.deleteById(2L)
        sector.maxCapacity = 1
        sectorRepository.saveAndFlush(sector)

        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(2)
        val events = listOf("ZUL0001", "ZUL0002").map { plate ->
            pool.submit<Throwable?> {
                start.await()
                runCatching {
                    parkingEventService.handle(
                        WebhookEventRequest(
                            licensePlate = plate,
                            eventType = WebhookEventType.ENTRY,
                            entryTime = Instant.parse("2025-01-01T12:00:00Z")
                        )
                    )
                }.exceptionOrNull()
            }
        }

        start.countDown()
        val failures = events.map { it.get(10, TimeUnit.SECONDS) }.filterNotNull()
        pool.shutdownNow()

        assertEquals(1, failures.size)
        assertTrue(failures.single() is ParkingLotFullException)
        assertEquals(1, vehicleStayRepository.findAll().count { it.status == VehicleStayStatus.ACTIVE })
        assertEquals(1, parkingSpotRepository.findAll().count { it.occupied })
    }

    private fun postEvent(body: Map<String, Any>) {
        mockMvc.post("/webhook") {
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(body)
        }.andExpect {
            status { isOk() }
        }
    }
}
