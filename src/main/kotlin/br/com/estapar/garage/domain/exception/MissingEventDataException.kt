package br.com.estapar.garage.domain.exception

class MissingEventDataException(field: String) : RuntimeException(
    "Missing required event field: $field"
)
