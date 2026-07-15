package br.com.estapar.garage.simulator.dto

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import java.math.BigDecimal
import java.time.LocalTime

class GarageConfigurationResponseTests {
    private val objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

    @Test
    fun `deserializes every simulator field used by the domain`() {
        val json = """
            {
              "garage": [
                {
                  "sector": "A",
                  "base_price": 40.5,
                  "max_capacity": 10,
                  "open_hour": "08:00",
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
        val sector = response.garage.single()
        val spot = response.spots.single()

        assertEquals("A", sector.sector)
        assertEquals(BigDecimal("40.5"), sector.basePrice)
        assertEquals(10, sector.maxCapacity)
        assertEquals(LocalTime.of(8, 0), sector.openHour)
        assertEquals(LocalTime.of(23, 59), sector.closeHour)
        assertEquals(1440, sector.durationLimitMinutes)
        assertEquals(1, spot.id)
        assertEquals(BigDecimal("-23.561684"), spot.latitude)
        assertEquals(BigDecimal("-46.655981"), spot.longitude)
        assertFalse(spot.occupied)
    }
    @Test
    fun `accepts camel case base price from the written challenge example`() {
        val json = """
            {
              "garage": [
                {
                  "sector": "A",
                  "basePrice": 10.0,
                  "max_capacity": 100
                }
              ],
              "spots": []
            }
        """.trimIndent()

        val response = objectMapper.readValue(json, GarageConfigurationResponse::class.java)

        assertEquals(BigDecimal("10.0"), response.garage.single().basePrice)
        assertEquals(100, response.garage.single().maxCapacity)
        assertEquals(LocalTime.MIDNIGHT, response.garage.single().openHour)
        assertEquals(1440, response.garage.single().durationLimitMinutes)
    }

}
