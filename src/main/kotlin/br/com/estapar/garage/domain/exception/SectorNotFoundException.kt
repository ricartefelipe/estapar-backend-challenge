package br.com.estapar.garage.domain.exception

class SectorNotFoundException(sectorCode: String) : RuntimeException(
    "Sector not found: $sectorCode"
)
