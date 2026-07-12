package br.com.estapar.garage.api.webhook

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.math.BigDecimal
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class WebhookEventRequestTests {
    private val objectMapper = jacksonObjectMapper().registerModule(JavaTimeModule())

    @Test
    fun `deserializes entry event using simulator payload format`() {
        val json = """
            {
              "license_plate": "ZUL0001",
              "entry_time": "2025-01-01T12:00:00.000Z",
              "event_type": "ENTRY"
            }
        """.trimIndent()

        val request = objectMapper.readValue(json, WebhookEventRequest::class.java)

        assertEquals("ZUL0001", request.licensePlate)
        assertEquals(WebhookEventType.ENTRY, request.eventType)
        assertEquals(Instant.parse("2025-01-01T12:00:00Z"), request.entryTime)
    }

    @Test
    fun `deserializes parked event using simulator payload format`() {
        val json = """
            {
              "license_plate": "ZUL0001",
              "lat": -23.561684,
              "lng": -46.655981,
              "event_type": "PARKED"
            }
        """.trimIndent()

        val request = objectMapper.readValue(json, WebhookEventRequest::class.java)

        assertEquals("ZUL0001", request.licensePlate)
        assertEquals(WebhookEventType.PARKED, request.eventType)
        assertEquals(BigDecimal("-23.561684"), request.lat)
        assertEquals(BigDecimal("-46.655981"), request.lng)
    }

    @Test
    fun `deserializes exit event using simulator payload format`() {
        val json = """
            {
              "license_plate": "ZUL0001",
              "exit_time": "2025-01-01T13:00:00.000Z",
              "event_type": "EXIT"
            }
        """.trimIndent()

        val request = objectMapper.readValue(json, WebhookEventRequest::class.java)

        assertEquals("ZUL0001", request.licensePlate)
        assertEquals(WebhookEventType.EXIT, request.eventType)
        assertEquals(Instant.parse("2025-01-01T13:00:00Z"), request.exitTime)
    }
}
