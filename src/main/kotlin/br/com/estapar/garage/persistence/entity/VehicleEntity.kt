package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version

@Entity
@Table(name = "vehicles")
open class VehicleEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    open var id: Long? = null,

    @Column(name = "license_plate", nullable = false, unique = true, length = 20)
    open var licensePlate: String,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
