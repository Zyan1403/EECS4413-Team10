package ca.yorku.eecs4413.estore.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import ca.yorku.eecs4413.estore.controller.dto.ApiError;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.ForbiddenException;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.OutOfStockException;
import ca.yorku.eecs4413.estore.service.PaymentDeniedException;
import ca.yorku.eecs4413.estore.service.PaymentUnavailableException;
import ca.yorku.eecs4413.estore.service.UnauthorizedException;
import jakarta.validation.ConstraintViolationException;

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
        String code = e.details().isEmpty() ? "BAD_REQUEST" : "VALIDATION_FAILED";
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.of(code, e.getMessage(), e.details()));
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

    /** Signed in but not allowed, e.g. a customer on an admin action. */
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> forbidden(ForbiddenException e) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", e.getMessage());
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
        List<FieldProblem> problems = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldProblem(f.getField(), f.getDefaultMessage()))
                .toList();
        String message = problems.stream()
                .map(p -> p.field() + ": " + p.message())
                .findFirst()
                .orElse("Invalid request body");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.of("VALIDATION_FAILED", message, problems));
    }

    /** {@code @Validated} path or query parameters failed their constraints. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> invalidParameters(ConstraintViolationException e) {
        List<FieldProblem> problems = e.getConstraintViolations().stream()
                .map(v -> {
                    String path = v.getPropertyPath().toString();
                    return new FieldProblem(path.substring(path.lastIndexOf('.') + 1), v.getMessage());
                })
                .toList();
        String message = problems.isEmpty() ? "Invalid request"
                : problems.get(0).field() + ": " + problems.get(0).message();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiError.of("VALIDATION_FAILED", message, problems));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Missing parameter '" + e.getParameterName() + "'");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> wrongMethod(HttpRequestMethodNotSupportedException e) {
        return error(HttpStatus.METHOD_NOT_ALLOWED, "BAD_REQUEST", "Method " + e.getMethod() + " is not allowed here");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> wrongContentType(HttpMediaTypeNotSupportedException e) {
        return error(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "BAD_REQUEST", "Send the body as application/json");
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiError> notAcceptable(HttpMediaTypeNotAcceptableException e) {
        return error(HttpStatus.NOT_ACCEPTABLE, "BAD_REQUEST", "This endpoint only returns application/json");
    }

    /** A broken file upload; no endpoint takes one. */
    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiError> badUpload(MultipartException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Malformed multipart request body");
    }

    /**
     * Anything unexpected: log the details, but don't leak them to the client. Spring's own
     * request errors that have no handler above keep their 4xx status instead of becoming 500.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        if (e instanceof ErrorResponse spring && spring.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(spring.getStatusCode())
                    .body(ApiError.of("BAD_REQUEST", "The request could not be processed"));
        }
        log.error("Unhandled error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong");
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }
}
