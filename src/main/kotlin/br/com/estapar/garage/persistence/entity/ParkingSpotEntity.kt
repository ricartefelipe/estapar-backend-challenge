package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.persistence.Version
import java.math.BigDecimal

@Entity
@Table(
    name = "parking_spots",
    uniqueConstraints = [UniqueConstraint(name = "uk_parking_spots_coordinates", columnNames = ["latitude", "longitude"])]
)
open class ParkingSpotEntity(
    @Id
    @Column(name = "id", nullable = false)
    open var id: Long,

    @Column(name = "sector_id", nullable = false)
    open var sectorId: Long,

    @Column(name = "latitude", nullable = false, precision = 10, scale = 7)
    open var latitude: BigDecimal,

    @Column(name = "longitude", nullable = false, precision = 10, scale = 7)
    open var longitude: BigDecimal,

    @Column(name = "occupied", nullable = false)
    open var occupied: Boolean = false,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
