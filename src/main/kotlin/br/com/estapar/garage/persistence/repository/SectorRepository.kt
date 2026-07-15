package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.SectorEntity
import org.springframework.data.jpa.repository.JpaRepository

interface SectorRepository : JpaRepository<SectorEntity, Long> {
    fun findByGarageIdAndCode(garageId: Long, code: String): SectorEntity?

    fun findAllByGarageIdOrderByCodeAsc(garageId: Long): List<SectorEntity>

    fun existsByGarageIdAndCode(garageId: Long, code: String): Boolean
}
