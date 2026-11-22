package ca.yorku.eecs4413.estore.service;

import java.util.List;

/**
 * One page of a longer list.
 *
 * @param page          which page this is, counting from 0
 * @param size          the most items a page holds
 * @param totalElements how many items there are across all pages
 */
public record PageResult<T>(List<T> content, int page, int size, long totalElements) {

    /** The largest page size a client may ask for. */
    public static final int MAX_SIZE = 100;

    /** How many pages there are; 0 when the list is empty. */
    public int totalPages() {
        return (int) ((totalElements + size - 1) / size);
    }

    /**
     * Checks the paging parameters a client sent.
     *
     * @return how many items come before this page (the SQL {@code OFFSET})
     * @throws BadRequestException if {@code page} is negative or so large the offset overflows,
     *                             or {@code size} is not 1 to {@link #MAX_SIZE}
     */
    static int checkParameters(int page, int size) {
        if (page < 0) {
            throw invalid("page", "must be 0 or more");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw invalid("size", "must be between 1 and " + MAX_SIZE);
        }
        long offset = (long) page * size;
        if (offset > Integer.MAX_VALUE) {
            throw invalid("page", "is too large");
        }
        return (int) offset;
    }

    private static BadRequestException invalid(String field, String message) {
        return new BadRequestException(field + ": " + message, List.of(new FieldProblem(field, message)));
    }
}
