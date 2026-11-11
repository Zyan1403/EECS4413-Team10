package ca.yorku.eecs4413.estore.service;

/** Thrown when a requested record does not exist. The controller layer maps it to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
