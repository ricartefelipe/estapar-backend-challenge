package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version
import java.math.BigDecimal

@Entity
@Table(name = "sectors")
open class SectorEntity(
    @Id
    @Column(name = "code", nullable = false, length = 20)
    open var code: String,

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    open var basePrice: BigDecimal,

    @Column(name = "max_capacity", nullable = false)
    open var maxCapacity: Int,

    @Column(name = "current_occupancy", nullable = false)
    open var currentOccupancy: Int = 0,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
