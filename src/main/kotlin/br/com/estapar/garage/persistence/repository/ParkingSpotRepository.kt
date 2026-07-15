package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.ParkingSpotEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.math.BigDecimal

interface ParkingSpotRepository : JpaRepository<ParkingSpotEntity, Long> {
    fun countBySectorId(sectorId: Long): Long

    fun countBySectorIdAndOccupiedTrue(sectorId: Long): Long

    fun findBySectorId(sectorId: Long): List<ParkingSpotEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        """
        select spot
        from ParkingSpotEntity spot, SectorEntity sector
        where spot.sectorId = sector.id
          and sector.garageId = :garageId
          and spot.occupied = false
        order by spot.id
        """
    )
    fun findAllAvailableForUpdate(@Param("garageId") garageId: Long): List<ParkingSpotEntity>

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    fun findByLatitudeAndLongitude(latitude: BigDecimal, longitude: BigDecimal): ParkingSpotEntity?
}
