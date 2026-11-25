package ca.yorku.eecs4413.estore.service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A cart or order asks for more than is in stock (HTTP 409, code {@code OUT_OF_STOCK}, C29).
 * Lists every line that is short, not just the first, so the shopper can fix them all at once.
 */
public class OutOfStockException extends ConflictException {

    private final transient List<StockProblem> problems;

    public OutOfStockException(List<StockProblem> problems) {
        this(summary(problems), problems);
    }

    public OutOfStockException(String message, List<StockProblem> problems) {
        super("OUT_OF_STOCK", message);
        this.problems = List.copyOf(problems);
    }

    public List<StockProblem> problems() {
        return problems;
    }

    /** One problem: its own sentence. Several: "Not enough stock for 2 items in your cart: ...; ...". */
    private static String summary(List<StockProblem> problems) {
        if (problems.size() == 1) {
            return problems.get(0).describe();
        }
        return "Not enough stock for " + problems.size() + " items in your cart: "
                + problems.stream().map(StockProblem::describe).collect(Collectors.joining("; "));
    }
}
