package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.GarageEntity
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param

interface GarageRepository : JpaRepository<GarageEntity, Long> {
    fun findByCode(code: String): GarageEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select garage from GarageEntity garage where garage.code = :code")
    fun findByCodeForUpdate(@Param("code") code: String): GarageEntity?
}
