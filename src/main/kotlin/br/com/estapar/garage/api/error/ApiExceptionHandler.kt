package br.com.estapar.garage.api.error

import br.com.estapar.garage.domain.exception.ActiveStayNotFoundException
import br.com.estapar.garage.domain.exception.ConcurrentParkingOperationException
import br.com.estapar.garage.domain.exception.GarageClosedException
import br.com.estapar.garage.domain.exception.GarageNotFoundException
import br.com.estapar.garage.domain.exception.InvalidGarageConfigurationException
import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import br.com.estapar.garage.domain.exception.MissingEventDataException
import br.com.estapar.garage.domain.exception.MissingRevenueParameterException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.garage.domain.exception.ParkingSpotUnavailableException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(
        MissingEventDataException::class,
        MissingRevenueParameterException::class,
        InvalidStayPeriodException::class,
        InvalidGarageConfigurationException::class,
        HttpMessageNotReadableException::class
    )
    fun handleBadRequest(exception: Exception): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiErrorResponse(exception.message.orEmpty()))

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(exception: MethodArgumentNotValidException): ResponseEntity<ApiErrorResponse> {
        val message = exception.bindingResult.fieldErrors
            .joinToString(", ") { "${it.field}: ${it.defaultMessage}" }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiErrorResponse(message))
    }

    @ExceptionHandler(
        ParkingLotFullException::class,
        ParkingSpotUnavailableException::class,
        GarageClosedException::class
    )
    fun handleConflict(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(ApiErrorResponse(exception.message.orEmpty()))

    @ExceptionHandler(
        ActiveStayNotFoundException::class,
        ParkingSpotNotFoundException::class,
        SectorNotFoundException::class,
        GarageNotFoundException::class
    )
    fun handleNotFound(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiErrorResponse(exception.message.orEmpty()))

    @ExceptionHandler(ConcurrentParkingOperationException::class)
    fun handleConcurrency(exception: ConcurrentParkingOperationException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
            .header("Retry-After", "1")
            .body(ApiErrorResponse(exception.message.orEmpty()))
}
