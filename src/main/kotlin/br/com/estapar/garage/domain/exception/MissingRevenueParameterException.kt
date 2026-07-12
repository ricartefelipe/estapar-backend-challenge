package br.com.estapar.garage.domain.exception

class MissingRevenueParameterException(parameter: String) : RuntimeException(
    "Missing required revenue parameter: $parameter"
)
