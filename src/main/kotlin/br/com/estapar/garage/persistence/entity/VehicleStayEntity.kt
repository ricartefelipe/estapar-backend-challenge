package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "vehicle_stays")
open class VehicleStayEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    open var id: Long? = null,

    @Column(name = "vehicle_id", nullable = false)
    open var vehicleId: Long,

    @Column(name = "sector_id", nullable = false)
    open var sectorId: Long,

    @Column(name = "parking_spot_id", nullable = false)
    open var parkingSpotId: Long,

    @Column(name = "entry_time", nullable = false)
    open var entryTime: Instant,

    @Column(name = "expected_exit_time", nullable = false)
    open var expectedExitTime: Instant,

    @Column(name = "parked_time")
    open var parkedTime: Instant? = null,

    @Column(name = "exit_time")
    open var exitTime: Instant? = null,

    @Column(name = "hourly_price", nullable = false, precision = 10, scale = 2)
    open var hourlyPrice: BigDecimal,

    @Column(name = "total_amount", precision = 10, scale = 2)
    open var totalAmount: BigDecimal? = null,

    @Column(name = "duration_limit_exceeded", nullable = false)
    open var durationLimitExceeded: Boolean = false,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    open var status: VehicleStayStatus = VehicleStayStatus.ACTIVE,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
