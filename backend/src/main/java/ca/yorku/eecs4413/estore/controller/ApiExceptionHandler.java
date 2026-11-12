package ca.yorku.eecs4413.estore.controller;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import ca.yorku.eecs4413.estore.controller.dto.ApiError;
import ca.yorku.eecs4413.estore.controller.dto.ApiError.FieldDetail;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.ForbiddenException;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.PaymentDeniedException;
import ca.yorku.eecs4413.estore.service.UnauthorizedException;
import jakarta.validation.ConstraintViolationException;

/**
 * Turns exceptions from any controller or service into the shared JSON error body, so
 * services never deal with HTTP status codes. The codes and statuses follow the API contract:
 * VALIDATION_FAILED/BAD_REQUEST 400, UNAUTHORIZED/INVALID_CREDENTIALS 401, PAYMENT_DENIED 402,
 * FORBIDDEN 403, NOT_FOUND 404, EMAIL_TAKEN/OUT_OF_STOCK/CART_EMPTY 409, INTERNAL_ERROR 500.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    // ---- Exceptions thrown by our own services ----

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException e) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> badRequest(BadRequestException e) {
        List<FieldDetail> details = e.details().stream().map(ApiExceptionHandler::detail).toList();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of(details.isEmpty() ? "BAD_REQUEST" : "VALIDATION_FAILED", e.getMessage(), details));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> unauthorized(UnauthorizedException e) {
        return error(HttpStatus.UNAUTHORIZED, e.code(), e.getMessage());
    }

    @ExceptionHandler(PaymentDeniedException.class)
    public ResponseEntity<ApiError> paymentDenied(PaymentDeniedException e) {
        return error(HttpStatus.PAYMENT_REQUIRED, "PAYMENT_DENIED", e.getMessage());
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ApiError> forbidden(ForbiddenException e) {
        return error(HttpStatus.FORBIDDEN, "FORBIDDEN", e.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> conflict(ConflictException e) {
        return error(HttpStatus.CONFLICT, e.code(), e.getMessage());
    }

    // ---- Problems with the request itself, found by Spring ----

    /** A request body failed its {@code @Valid} constraints: every bad field is listed in {@code details}. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException e) {
        List<FieldDetail> details = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldDetail(f.getField(), f.getDefaultMessage()))
                .toList();
        return validationFailed(details);
    }

    /** {@code @Validated} path or query parameters failed their constraints. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> invalidParameters(ConstraintViolationException e) {
        List<FieldDetail> details = e.getConstraintViolations().stream()
                .map(v -> new FieldDetail(lastNode(v.getPropertyPath().toString()), v.getMessage()))
                .toList();
        return validationFailed(details);
    }

    /** The body is missing or is not valid JSON. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Malformed JSON request body");
    }

    /** A path or query value has the wrong type, e.g. {@code /api/items/abc}. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> badParameter(MethodArgumentTypeMismatchException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Invalid value for '" + e.getName() + "'");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException e) {
        return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Missing parameter '" + e.getParameterName() + "'");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> noSuchEndpoint(NoResourceFoundException e) {
        return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "No endpoint at /" + e.getResourcePath());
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

    // ---- Everything else ----

    /** Anything unexpected: log the details, but don't leak them to the client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        log.error("Unhandled error", e);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Something went wrong");
    }

    private static ResponseEntity<ApiError> validationFailed(List<FieldDetail> details) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("VALIDATION_FAILED", "Validation failed", details));
    }

    private static FieldDetail detail(FieldProblem p) {
        return new FieldDetail(p.field(), p.message());
    }

    /** {@code "create.request.email"} becomes {@code "email"}. */
    private static String lastNode(String path) {
        return path.substring(path.lastIndexOf('.') + 1);
    }

    private static ResponseEntity<ApiError> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }
}
