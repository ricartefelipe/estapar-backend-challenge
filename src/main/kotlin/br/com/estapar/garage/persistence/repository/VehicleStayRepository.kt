package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.VehicleStayEntity
import br.com.estapar.garage.persistence.entity.VehicleStayStatus
import org.springframework.data.jpa.repository.JpaRepository

interface VehicleStayRepository : JpaRepository<VehicleStayEntity, Long> {
    fun findFirstByLicensePlateAndStatusOrderByEntryTimeDesc(
        licensePlate: String,
        status: VehicleStayStatus
    ): VehicleStayEntity?

    fun existsByLicensePlateAndStatus(
        licensePlate: String,
        status: VehicleStayStatus
    ): Boolean
}
