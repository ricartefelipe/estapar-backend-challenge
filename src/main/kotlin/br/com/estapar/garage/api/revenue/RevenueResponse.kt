package br.com.estapar.garage.api.revenue

import java.math.BigDecimal
import java.time.Instant

data class RevenueResponse(
    val amount: BigDecimal,
    val currency: String = "BRL",
    val timestamp: Instant
)
