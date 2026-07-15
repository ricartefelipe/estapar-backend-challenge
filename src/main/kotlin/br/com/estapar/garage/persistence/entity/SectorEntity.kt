package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import jakarta.persistence.Version
import java.math.BigDecimal
import java.time.LocalTime

@Entity
@Table(
    name = "sectors",
    uniqueConstraints = [UniqueConstraint(name = "uk_sectors_garage_code", columnNames = ["garage_id", "code"])]
)
open class SectorEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    open var id: Long? = null,

    @Column(name = "garage_id", nullable = false)
    open var garageId: Long,

    @Column(name = "code", nullable = false, length = 20)
    open var code: String,

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    open var basePrice: BigDecimal,

    @Column(name = "max_capacity", nullable = false)
    open var maxCapacity: Int,

    @Column(name = "current_occupancy", nullable = false)
    open var currentOccupancy: Int = 0,

    @Column(name = "open_hour", nullable = false)
    open var openHour: LocalTime,

    @Column(name = "close_hour", nullable = false)
    open var closeHour: LocalTime,

    @Column(name = "duration_limit_minutes", nullable = false)
    open var durationLimitMinutes: Int,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
