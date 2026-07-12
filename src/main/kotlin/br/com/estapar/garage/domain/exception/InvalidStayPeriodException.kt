package br.com.estapar.garage.domain.exception

class InvalidStayPeriodException : RuntimeException(
    "Exit time must be greater than or equal to entry time"
)
