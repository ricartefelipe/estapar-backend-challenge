package br.com.estapar.garage.bootstrap

import br.com.estapar.garage.persistence.entity.GarageEntity
import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.ParkingSpotRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.simulator.client.GarageSimulatorClient
import br.com.estapar.garage.simulator.dto.GarageConfigurationResponse
import br.com.estapar.garage.simulator.dto.GarageSectorResponse
import br.com.estapar.garage.simulator.dto.GarageSpotResponse
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import java.time.LocalTime
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GarageBootstrapServiceTests {
    private val client = mock(GarageSimulatorClient::class.java)
    private val garageRepository = mock(GarageRepository::class.java)
    private val sectorRepository = mock(SectorRepository::class.java)
    private val spotRepository = mock(ParkingSpotRepository::class.java)
    private val service = GarageBootstrapService(
        client,
        garageRepository,
        sectorRepository,
        spotRepository,
        "GARAGE-1"
    )

    @Test
    fun `stores operating hours duration limit and initial occupancy`() {
        val garage = GarageEntity(id = 1L, code = "GARAGE-1", name = "Garage")
        val sector = SectorEntity(
            id = 10L,
            garageId = 1L,
            code = "A",
            basePrice = BigDecimal("40.50"),
            maxCapacity = 2,
            openHour = LocalTime.of(8, 0),
            closeHour = LocalTime.of(23, 59),
            durationLimitMinutes = 120
        )
        val configuration = GarageConfigurationResponse(
            garage = listOf(
                GarageSectorResponse(
                    sector = "A",
                    basePrice = BigDecimal("40.50"),
                    maxCapacity = 2,
                    openHour = LocalTime.of(8, 0),
                    closeHour = LocalTime.of(23, 59),
                    durationLimitMinutes = 120
                )
            ),
            spots = listOf(
                GarageSpotResponse(
                    id = 1L,
                    sector = "A",
                    latitude = BigDecimal("-23.5616840"),
                    longitude = BigDecimal("-46.6559810"),
                    occupied = true
                )
            )
        )

        `when`(client.getGarage()).thenReturn(configuration)
        `when`(garageRepository.findByCode("GARAGE-1")).thenReturn(garage)
        `when`(sectorRepository.findByGarageIdAndCode(1L, "A")).thenReturn(null).thenReturn(sector)
        `when`(spotRepository.findById(1L)).thenReturn(Optional.empty())
        `when`(sectorRepository.findAllByGarageIdOrderByCodeAsc(1L)).thenReturn(listOf(sector))
        `when`(spotRepository.countBySectorId(10L)).thenReturn(1)
        `when`(spotRepository.countBySectorIdAndOccupiedTrue(10L)).thenReturn(1)

        service.loadGarageConfiguration()

        val sectorCaptor = ArgumentCaptor.forClass(SectorEntity::class.java)
        verify(sectorRepository).save(sectorCaptor.capture())
        assertEquals(LocalTime.of(8, 0), sectorCaptor.value.openHour)
        assertEquals(LocalTime.of(23, 59), sectorCaptor.value.closeHour)
        assertEquals(120, sectorCaptor.value.durationLimitMinutes)

        val spotCaptor = ArgumentCaptor.forClass(ParkingSpotEntity::class.java)
        verify(spotRepository).save(spotCaptor.capture())
        assertTrue(spotCaptor.value.occupied)
        assertEquals(1, sector.currentOccupancy)
    }
}
