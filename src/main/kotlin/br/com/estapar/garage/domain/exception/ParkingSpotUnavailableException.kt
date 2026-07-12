package br.com.estapar.garage.domain.exception

class ParkingSpotUnavailableException : RuntimeException(
    "Parking spot is already occupied"
)
