package br.com.estapar.garage.domain.exception

class GarageClosedException : RuntimeException(
    "No sector is open for entry at the informed time"
)
