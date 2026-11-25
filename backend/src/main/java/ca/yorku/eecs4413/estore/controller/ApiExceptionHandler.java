package ca.yorku.eecs4413.estore.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import ca.yorku.eecs4413.estore.controller.dto.ApiError;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OutOfStockException;
import ca.yorku.eecs4413.estore.service.PaymentDeniedException;
import ca.yorku.eecs4413.estore.service.PaymentUnavailableException;
import ca.yorku.eecs4413.estore.service.UnauthorizedException;

/**
 * Turns exceptions from any controller or service into the shared JSON error body, so
 * services never deal with HTTP status codes. Add a handler here for each new service exception.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
    }

    /** The request is well-formed but not acceptable, e.g. an expired card. */
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> badRequest(BadRequestException e) {
        return error(HttpStatus.BAD_REQUEST, e.details().isEmpty() ? "BAD_REQUEST" : "VALIDATION_FAILED", e.getMessage());
    }

    /** Wrong email or password (INVALID_CREDENTIALS), or not signed in (UNAUTHORIZED). */
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> unauthorized(UnauthorizedException e) {
        return error(HttpStatus.UNAUTHORIZED, e.code(), e.getMessage());
    }

    /** The request clashes with saved data, e.g. EMAIL_TAKEN. */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> conflict(ConflictException e) {
        return error(HttpStatus.CONFLICT, e.code(), e.getMessage());
    }

    /**
     * Not enough stock (C29). Same 409 and OUT_OF_STOCK code as other conflicts, plus one
     * {@code details} entry per short line:
     * {@code { "itemId": 1, "name": "...", "requested": 5, "available": 3, "discontinued": false }}.
     */
    @ExceptionHandler(OutOfStockException.class)
    public ResponseEntity<ApiError> outOfStock(OutOfStockException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(e.code(), e.getMessage(), e.problems()));
    }

    /** The card was declined at checkout: exactly "Credit Card Authorization Failed." (C43). */
    @ExceptionHandler(PaymentDeniedException.class)
    public ResponseEntity<ApiError> paymentDenied(PaymentDeniedException e) {
        return error(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_DENIED", e.getMessage());
    }

    /** The payment service is down; the order was not placed. */
    @ExceptionHandler(PaymentUnavailableException.class)
    public ResponseEntity<ApiError> paymentUnavailable(PaymentUnavailableException e) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_UNAVAILABLE", e.getMessage());
    }

    /** The body is missing or is not valid JSON. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Malformed JSON request body");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> noSuchEndpoint(NoResourceFoundException e) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "No endpoint at /" + e.getResourcePath());
    }

    /** A path or query value has the wrong type, e.g. {@code /api/items/abc}. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> badParameter(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid value for '" + e.getName() + "'");
    }

    /** A request body failed its {@code @Valid} constraints. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .findFirst()
                .orElse("Invalid request body");
        return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
    }

    /** Anything unexpected: log the details, but don't leak them to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        log.error("Unhandled error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }
}
