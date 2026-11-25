package ca.yorku.eecs4413.estore.service;

/** The caller is signed in but not allowed to do this, e.g. a customer on an admin endpoint (HTTP 403). */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
