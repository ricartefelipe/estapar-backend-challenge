package br.com.estapar.garage.persistence.repository

import br.com.estapar.garage.persistence.entity.SectorEntity
import org.springframework.data.jpa.repository.JpaRepository

interface SectorRepository : JpaRepository<SectorEntity, String>
