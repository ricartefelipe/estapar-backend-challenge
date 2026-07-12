package br.com.estapar.garage.api.error

import br.com.estapar.garage.domain.exception.ActiveStayNotFoundException
import br.com.estapar.garage.domain.exception.InvalidStayPeriodException
import br.com.estapar.garage.domain.exception.MissingEventDataException
import br.com.estapar.garage.domain.exception.MissingRevenueParameterException
import br.com.estapar.garage.domain.exception.ParkingLotFullException
import br.com.estapar.garage.domain.exception.ParkingSpotNotFoundException
import br.com.estapar.garage.domain.exception.ParkingSpotUnavailableException
import br.com.estapar.garage.domain.exception.SectorNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(
        MissingEventDataException::class,
        MissingRevenueParameterException::class,
        InvalidStayPeriodException::class
    )
    fun handleBadRequest(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiErrorResponse(exception.message.orEmpty()))

    @ExceptionHandler(
        ParkingLotFullException::class,
        ParkingSpotUnavailableException::class
    )
    fun handleConflict(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.CONFLICT).body(ApiErrorResponse(exception.message.orEmpty()))

    @ExceptionHandler(
        ActiveStayNotFoundException::class,
        ParkingSpotNotFoundException::class,
        SectorNotFoundException::class
    )
    fun handleNotFound(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiErrorResponse(exception.message.orEmpty()))
}
