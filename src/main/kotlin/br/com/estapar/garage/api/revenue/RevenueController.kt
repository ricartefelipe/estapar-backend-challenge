package br.com.estapar.garage.api.revenue

import br.com.estapar.garage.domain.exception.MissingRevenueParameterException
import br.com.estapar.garage.domain.revenue.RevenueService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@RestController
@RequestMapping("/revenue")
class RevenueController(
    private val revenueService: RevenueService
) {
    @GetMapping
    fun getRevenue(
        @RequestParam(required = false) date: LocalDate?,
        @RequestParam(required = false) sector: String?,
        @RequestBody(required = false) request: RevenueRequest?
    ): RevenueResponse {
        val revenueDate = date ?: request?.date ?: throw MissingRevenueParameterException("date")
        val sectorCode = sector ?: request?.sector ?: throw MissingRevenueParameterException("sector")

        return revenueService.getRevenue(revenueDate, sectorCode)
    }
}
