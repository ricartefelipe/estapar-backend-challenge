package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.math.BigDecimal

interface ParkingSpotRepository : JpaRepository<ParkingSpotEntity, Long> {
    fun countBySectorCode(sectorCode: String): Long

    fun countBySectorCodeAndOccupiedTrue(sectorCode: String): Long

    fun findBySectorCode(sectorCode: String): List<ParkingSpotEntity>

    fun findAllByOccupiedFalseOrderByIdAsc(): List<ParkingSpotEntity>

    fun findFirstByOccupiedFalseOrderByIdAsc(): ParkingSpotEntity?

    fun findFirstBySectorCodeAndOccupiedFalseOrderByIdAsc(sectorCode: String): ParkingSpotEntity?

    fun findByLatitudeAndLongitude(latitude: BigDecimal, longitude: BigDecimal): ParkingSpotEntity?
}
