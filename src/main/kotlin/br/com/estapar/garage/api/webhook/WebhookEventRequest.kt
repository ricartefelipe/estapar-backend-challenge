package br.com.estapar.garage.api.webhook

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import com.fasterxml.jackson.databind.PropertyNamingStrategies
import com.fasterxml.jackson.databind.annotation.JsonNaming
import java.math.BigDecimal
import java.time.Instant

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy::class)
data class WebhookEventRequest(
    val licensePlate: String,
    val eventType: WebhookEventType,
    val entryTime: Instant? = null,
    val exitTime: Instant? = null,
    val lat: BigDecimal? = null,
    val lng: BigDecimal? = null
)
