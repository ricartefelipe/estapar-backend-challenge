package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.VehicleStayEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.time.Instant

interface VehicleStayRepository : JpaRepository<VehicleStayEntity, Long> {
    fun findFirstByLicensePlateAndStatusOrderByEntryTimeDesc(
        licensePlate: String,
        status: VehicleStayStatus
    ): VehicleStayEntity?

    fun existsByLicensePlateAndStatus(
        licensePlate: String,
        status: VehicleStayStatus
    ): Boolean

    @Query("""
        select sum(vehicleStay.totalAmount)
        from VehicleStayEntity vehicleStay
        where vehicleStay.sectorCode = :sectorCode
          and vehicleStay.status = :status
          and vehicleStay.exitTime >= :start
          and vehicleStay.exitTime < :end
    """)
    fun sumTotalAmountBySectorAndExitTime(
        @Param("sectorCode") sectorCode: String,
        @Param("status") status: VehicleStayStatus,
        @Param("start") start: Instant,
        @Param("end") end: Instant
    ): BigDecimal?
}
