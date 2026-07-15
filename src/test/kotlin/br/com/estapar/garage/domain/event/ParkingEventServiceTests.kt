package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.api.webhook.WebhookEventType
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doNothing
import org.mockito.Mockito.doThrow
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.springframework.dao.TransientDataAccessResourceException
import java.time.Instant

class ParkingEventServiceTests {
    private val transactionalService = mock(ParkingEventTransactionalService::class.java)
    private val event = WebhookEventRequest(
        licensePlate = "ZUL0001",
        eventType = WebhookEventType.ENTRY,
        entryTime = Instant.parse("2025-01-01T12:00:00Z")
    )

    @Test
    fun `retries transient concurrency failure`() {
        doThrow(TransientDataAccessResourceException("lock"))
            .doThrow(TransientDataAccessResourceException("lock"))
            .doNothing()
            .`when`(transactionalService)
            .handle(event)

        ParkingEventService(transactionalService, maxAttempts = 3, backoffMillis = 0).handle(event)

        verify(transactionalService, times(3)).handle(event)
    }
}
