package br.com.estapar.garage.domain.revenue

import br.com.estapar.garage.api.revenue.RevenueResponse
import br.com.estapar.garage.domain.exception.GarageNotFoundException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import br.com.estapar.garage.persistence.repository.GarageRepository
import br.com.estapar.garage.persistence.repository.SectorRepository
import br.com.estapar.garage.persistence.repository.VehicleStayRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@Service
class RevenueService(
    private val vehicleStayRepository: VehicleStayRepository,
    private val sectorRepository: SectorRepository,
    private val garageRepository: GarageRepository,
    @Value("\${parking.garage-code:GARAGE-1}") private val garageCode: String
) {
    @Transactional(readOnly = true)
    fun getRevenue(date: LocalDate, sectorCode: String): RevenueResponse {
        val garage = garageRepository.findByCode(garageCode)
            ?: throw GarageNotFoundException(garageCode)
        val normalizedSectorCode = sectorCode.trim().uppercase(Locale.ROOT)
        val sector = sectorRepository.findByGarageIdAndCode(checkNotNull(garage.id), normalizedSectorCode)
            ?: throw SectorNotFoundException(normalizedSectorCode)

        val start = date.atStartOfDay(ZoneOffset.UTC).toInstant()
        val end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
        val amount = vehicleStayRepository.sumTotalAmountBySectorAndExitTime(
            sectorId = checkNotNull(sector.id),
            status = VehicleStayStatus.FINISHED,
            start = start,
            end = end
        ) ?: BigDecimal.ZERO

        return RevenueResponse(
            amount = amount.setScale(2, RoundingMode.HALF_UP),
            timestamp = Instant.now()
        )
    }
}
