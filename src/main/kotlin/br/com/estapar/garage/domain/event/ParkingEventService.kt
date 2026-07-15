package br.com.estapar.garage.domain.event

import br.com.estapar.garage.api.webhook.WebhookEventRequest
import br.com.estapar.garage.domain.exception.ConcurrentParkingOperationException
import org.springframework.beans.factory.annotation.Value
import org.springframework.dao.TransientDataAccessException
import org.springframework.stereotype.Service

@Service
class ParkingEventService(
    private val transactionalService: ParkingEventTransactionalService,
    @Value("\${parking.concurrency.max-attempts:3}") private val maxAttempts: Int,
    @Value("\${parking.concurrency.backoff-millis:25}") private val backoffMillis: Long
) {
    fun handle(request: WebhookEventRequest) {
        var lastFailure: TransientDataAccessException? = null

        repeat(maxAttempts.coerceAtLeast(1)) { attempt ->
            try {
                transactionalService.handle(request)
                return
            } catch (exception: TransientDataAccessException) {
                lastFailure = exception
                if (attempt < maxAttempts - 1) {
                    sleepBeforeRetry(attempt)
                }
            }
        }

        throw ConcurrentParkingOperationException(checkNotNull(lastFailure))
    }

    private fun sleepBeforeRetry(attempt: Int) {
        try {
            Thread.sleep(backoffMillis.coerceAtLeast(0) * (attempt + 1))
        } catch (exception: InterruptedException) {
            Thread.currentThread().interrupt()
            throw ConcurrentParkingOperationException(exception)
        }
    }
}
