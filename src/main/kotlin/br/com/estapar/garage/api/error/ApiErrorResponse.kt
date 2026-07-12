package br.com.estapar.garage.api.error

import java.time.Instant

data class ApiErrorResponse(
    val message: String,
    val timestamp: Instant = Instant.now()
)
