package br.com.estapar.garage.api.webhook

import br.com.estapar.garage.domain.event.ParkingEventService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/webhook")
class WebhookController(
    private val parkingEventService: ParkingEventService
) {
    @PostMapping
    fun receive(@Valid @RequestBody request: WebhookEventRequest): ResponseEntity<Void> {
        parkingEventService.handle(request)
        return ResponseEntity.ok().build()
    }
}
