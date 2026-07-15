package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.VehicleEntity
import org.springframework.data.jpa.repository.JpaRepository

interface VehicleRepository : JpaRepository<VehicleEntity, Long> {
    fun findByLicensePlate(licensePlate: String): VehicleEntity?
}
