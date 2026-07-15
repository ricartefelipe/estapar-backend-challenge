package br.com.estapar.garage.domain.revenue

import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.persistence.entity.GarageEntity
import br.com.estapar.garage.persistence.entity.SectorEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.persistence.repository.VehicleStayRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RevenueServiceTests {
    private val stayRepository = mock(VehicleStayRepository::class.java)
    private val sectorRepository = mock(SectorRepository::class.java)
    private val garageRepository = mock(GarageRepository::class.java)
    private val service = RevenueService(stayRepository, sectorRepository, garageRepository, "GARAGE-1")

    private val garage = GarageEntity(id = 1L, code = "GARAGE-1", name = "Garage")
    private val sector = SectorEntity(
        id = 10L,
        garageId = 1L,
        code = "A",
        basePrice = BigDecimal("10.00"),
        maxCapacity = 10,
        openHour = LocalTime.MIDNIGHT,
        closeHour = LocalTime.MIDNIGHT,
        durationLimitMinutes = 1440
    )

    @Test
    fun `sums finished stays inside requested UTC day`() {
        `when`(garageRepository.findByCode("GARAGE-1")).thenReturn(garage)
        `when`(sectorRepository.findByGarageIdAndCode(1L, "A")).thenReturn(sector)
        `when`(
            stayRepository.sumTotalAmountBySectorAndExitTime(
                10L,
                VehicleStayStatus.FINISHED,
                Instant.parse("2025-01-01T00:00:00Z"),
                Instant.parse("2025-01-02T00:00:00Z")
            )
        ).thenReturn(BigDecimal("42.5"))

        val response = service.getRevenue(LocalDate.parse("2025-01-01"), " a ")

        assertEquals(BigDecimal("42.50"), response.amount)
        assertEquals("BRL", response.currency)
        verify(stayRepository).sumTotalAmountBySectorAndExitTime(
            10L,
            VehicleStayStatus.FINISHED,
            Instant.parse("2025-01-01T00:00:00Z"),
            Instant.parse("2025-01-02T00:00:00Z")
        )
    }

    @Test
    fun `rejects unknown sector`() {
        `when`(garageRepository.findByCode("GARAGE-1")).thenReturn(garage)
        `when`(sectorRepository.findByGarageIdAndCode(1L, "X")).thenReturn(null)

        assertFailsWith<SectorNotFoundException> {
            service.getRevenue(LocalDate.parse("2025-01-01"), "X")
        }
    }
}
