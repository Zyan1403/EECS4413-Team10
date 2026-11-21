package ca.yorku.eecs4413.estore.service;

/** One invalid field of a request, e.g. {@code ("email", "must be a valid email")}. */
public record FieldProblem(String field, String message) {
}
