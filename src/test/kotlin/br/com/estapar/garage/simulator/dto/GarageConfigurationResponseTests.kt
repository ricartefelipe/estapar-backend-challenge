package br.com.estapar.garage.simulator.dto

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.math.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

class GarageConfigurationResponseTests {
    private val objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

    @Test
    fun `deserializes simulator garage response`() {
        val json = """
            {
              "garage": [
                {
                  "sector": "A",
                  "base_price": 40.5,
                  "max_capacity": 10,
                  "open_hour": "00:00",
                  "close_hour": "23:59",
                  "duration_limit_minutes": 1440
                }
              ],
              "spots": [
                {
                  "id": 1,
                  "sector": "A",
                  "lat": -23.561684,
                  "lng": -46.655981,
                  "occupied": false
                }
              ]
            }
        """.trimIndent()

        val response = objectMapper.readValue(json, GarageConfigurationResponse::class.java)

        assertEquals(1, response.garage.size)
        assertEquals("A", response.garage.first().sector)
        assertEquals(BigDecimal("40.5"), response.garage.first().basePrice)
        assertEquals(10, response.garage.first().maxCapacity)
        assertEquals(1, response.spots.size)
        assertEquals(1, response.spots.first().id)
        assertEquals(BigDecimal("-23.561684"), response.spots.first().latitude)
        assertEquals(BigDecimal("-46.655981"), response.spots.first().longitude)
    }
}
