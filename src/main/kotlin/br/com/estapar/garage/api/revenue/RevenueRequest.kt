package br.com.estapar.garage.api.revenue

import java.time.LocalDate

data class RevenueRequest(
    val date: LocalDate? = null,
    val sector: String? = null
)
