package br.com.estapar.garage.domain.exception

class GarageNotFoundException(code: String) : RuntimeException(
    "Garage not found: $code"
)
