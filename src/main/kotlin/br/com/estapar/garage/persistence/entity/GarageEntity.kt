package br.com.estapar.garage.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.Version

@Entity
@Table(name = "garages")
open class GarageEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    open var id: Long? = null,

    @Column(name = "code", nullable = false, unique = true, length = 50)
    open var code: String,

    @Column(name = "name", nullable = false, length = 120)
    open var name: String,

    @Version
    @Column(name = "version", nullable = false)
    open var version: Long = 0
)
