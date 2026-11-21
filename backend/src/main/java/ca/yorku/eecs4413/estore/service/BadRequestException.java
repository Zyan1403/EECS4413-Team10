package ca.yorku.eecs4413.estore.service;

import java.util.List;

/** The request is well-formed but not acceptable (HTTP 400). Use {@code details} for per-field problems. */
public class BadRequestException extends RuntimeException {

    private final transient List<FieldProblem> details;

    public BadRequestException(String message) {
        this(message, List.of());
    }

    public BadRequestException(String message, List<FieldProblem> details) {
        super(message);
        this.details = List.copyOf(details);
    }

    public List<FieldProblem> details() {
        return details;
    }
}
