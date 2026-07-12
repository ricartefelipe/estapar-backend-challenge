package br.com.estapar.garage.domain.exception

class ActiveStayNotFoundException(licensePlate: String) : RuntimeException(
    "Active stay not found for license plate $licensePlate"
)
