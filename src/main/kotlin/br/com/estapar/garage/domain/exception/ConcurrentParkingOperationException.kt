package br.com.estapar.garage.domain.exception

class ConcurrentParkingOperationException(cause: Throwable) : RuntimeException(
    "Parking operation could not be completed because of a concurrent update. Retry the request.",
    cause
)
