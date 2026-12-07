package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.SalesHistoryService.Sale;

/** Admin sales history (T37), with the DAOs mocked. */
class SalesHistoryServiceTest {

    private static final User SAM = new User(2L, "sam@example.com", "hash", "Sam", "Lee", null, "CUSTOMER", null, null);
    private static final User ADA = new User(3L, "ada@example.com", "hash", "Ada", "Byron", null, "CUSTOMER", null, null);
    private static final LocalDate NOV_1 = LocalDate.of(2026, 11, 1);
    private static final LocalDate NOV_30 = LocalDate.of(2026, 11, 30);

    private OrderDao orderDao;
    private UserDao userDao;
    private SalesHistoryService service;

    private static Order order(long id, long userId, String status) {
        BigDecimal subtotal = new BigDecimal("100.00");
        BigDecimal tax = new BigDecimal("13.00");
        return new Order(id, userId, status, subtotal, tax, BigDecimal.ZERO, subtotal.add(tax),
                "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada", "M4B 1B3", null,
                "VISA", "4242", "PAY-1", Instant.parse("2026-11-01T10:00:00Z"));
    }

    private static OrderItem line(long orderId) {
        return new OrderItem(1L, orderId, 9L, "Stratocaster", new BigDecimal("50.00"), 2);
    }

    @BeforeEach
    void setUp() {
        orderDao = mock(OrderDao.class);
        userDao = mock(UserDao.class);
        service = new SalesHistoryService(orderDao, userDao);
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(userDao.findById(3L)).thenReturn(Optional.of(ADA));
    }

    // ---- sales history (A01-A04) ----

    @Test
    void passesEveryFilterAndThePagingToTheDao() {
        when(orderDao.search(2L, 9L, NOV_1, NOV_30, 10, 20)).thenReturn(List.of(order(5L, 2L, "PAID")));
        when(orderDao.findLines(5L)).thenReturn(List.of(line(5L)));
        when(orderDao.count(2L, 9L, NOV_1, NOV_30)).thenReturn(21L);

        PageResult<Sale> page = service.salesHistory(2L, 9L, NOV_1, NOV_30, 2, 10);

        assertThat(page.content()).hasSize(1);
        Sale sale = page.content().get(0);
        assertThat(sale.details().order().id()).isEqualTo(5L);
        assertThat(sale.details().lines()).containsExactly(line(5L));
        assertThat(sale.customer()).isEqualTo(SAM);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(21);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void noFiltersListsEveryOrder() {
        when(orderDao.search(null, null, null, null, 20, 0)).thenReturn(List.of());

        PageResult<Sale> page = service.salesHistory(null, null, null, null, 0, 20);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalPages()).isZero();
        verify(orderDao).count(null, null, null, null);
    }

    @Test
    void eachCustomerIsLookedUpOncePerPage() {
        when(orderDao.search(null, null, null, null, 20, 0))
                .thenReturn(List.of(order(7L, 2L, "PAID"), order(6L, 3L, "PAID"), order(5L, 2L, "PAID")));

        PageResult<Sale> page = service.salesHistory(null, null, null, null, 0, 20);

        assertThat(page.content()).extracting(Sale::customer).containsExactly(SAM, ADA, SAM);
        verify(userDao, times(1)).findById(2L);
        verify(userDao, times(1)).findById(3L);
    }

    @Test
    void deniedPaymentAttemptsAreShown() {
        when(orderDao.search(null, null, null, null, 20, 0)).thenReturn(List.of(order(8L, 2L, "PAYMENT_DENIED")));

        PageResult<Sale> page = service.salesHistory(null, null, null, null, 0, 20);

        assertThat(page.content().get(0).details().order().status()).isEqualTo("PAYMENT_DENIED");
    }

    @Test
    void onlyOneEndOfTheRangeIsAllowed() {
        service.salesHistory(null, null, NOV_30, null, 0, 20);
        service.salesHistory(null, null, null, NOV_1, 0, 20);

        verify(orderDao).search(null, null, NOV_30, null, 20, 0);
        verify(orderDao).search(null, null, null, NOV_1, 20, 0);
    }

    @Test
    void oneDayRangeIsAllowed() {
        service.salesHistory(null, null, NOV_1, NOV_1, 0, 20);

        verify(orderDao).search(null, null, NOV_1, NOV_1, 20, 0);
    }

    @Test
    void fromAfterToIsRejected() {
        assertThatThrownBy(() -> service.salesHistory(null, null, NOV_30, NOV_1, 0, 20))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("from: must be on or before 'to'")
                .satisfies(e -> assertThat(((BadRequestException) e).details())
                        .containsExactly(new FieldProblem("from", "must be on or before 'to'")));
        verify(orderDao, never()).search(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void datesTheDatabaseCannotCompareAreRejected() {
        assertThatThrownBy(() -> service.salesHistory(null, null, LocalDate.of(10000, 1, 1), null, 0, 20))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("from: must be between 0001-01-01 and 9999-12-31");
        assertThatThrownBy(() -> service.salesHistory(null, null, null, LocalDate.of(0, 12, 31), 0, 20))
                .isInstanceOf(BadRequestException.class)
                .hasMessageStartingWith("to: ");
        verify(orderDao, never()).search(any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void badPagingIsRejected() {
        assertThatThrownBy(() -> service.salesHistory(null, null, null, null, -1, 20))
                .isInstanceOf(BadRequestException.class).hasMessage("page: must be 0 or more");
        assertThatThrownBy(() -> service.salesHistory(null, null, null, null, 0, 101))
                .isInstanceOf(BadRequestException.class).hasMessage("size: must be between 1 and 100");
    }

    // ---- one order (A05) ----

    @Test
    void orderHasLinesAndCustomerWhateverItsStatus() {
        when(orderDao.findById(8L)).thenReturn(Optional.of(order(8L, 3L, "PAYMENT_DENIED")));
        when(orderDao.findLines(8L)).thenReturn(List.of(line(8L)));

        Sale sale = service.order(8L);

        assertThat(sale.details().order().status()).isEqualTo("PAYMENT_DENIED");
        assertThat(sale.details().lines()).containsExactly(line(8L));
        assertThat(sale.customer()).isEqualTo(ADA);
    }

    @Test
    void unknownOrderIsNotFound() {
        when(orderDao.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.order(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Order 99 not found");
    }

    @Test
    void orderWhoseAccountIsGoneStillShows() {
        when(orderDao.findById(5L)).thenReturn(Optional.of(order(5L, 42L, "PAID")));
        when(userDao.findById(42L)).thenReturn(Optional.empty());

        assertThat(service.order(5L).customer()).isNull();
    }
}
