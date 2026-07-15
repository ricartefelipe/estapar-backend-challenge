package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.VehicleStayEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal
import java.time.Instant

interface VehicleStayRepository : JpaRepository<VehicleStayEntity, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        select stay
        from VehicleStayEntity stay
        where stay.vehicleId = :vehicleId
          and stay.status = :status
        order by stay.entryTime desc
        """
    )
    fun findActiveForUpdate(
        @Param("vehicleId") vehicleId: Long,
        @Param("status") status: VehicleStayStatus
    ): List<VehicleStayEntity>

    fun findFirstByVehicleIdOrderByEntryTimeDesc(vehicleId: Long): VehicleStayEntity?

    fun existsByVehicleIdAndStatus(vehicleId: Long, status: VehicleStayStatus): Boolean

    @Query(
        """
        select sum(vehicleStay.totalAmount)
        from VehicleStayEntity vehicleStay
        where vehicleStay.sectorId = :sectorId
          and vehicleStay.status = :status
          and vehicleStay.exitTime >= :start
          and vehicleStay.exitTime < :end
        """
    )
    fun sumTotalAmountBySectorAndExitTime(
        @Param("sectorId") sectorId: Long,
        @Param("status") status: VehicleStayStatus,
        @Param("start") start: Instant,
        @Param("end") end: Instant
    ): BigDecimal?
}
