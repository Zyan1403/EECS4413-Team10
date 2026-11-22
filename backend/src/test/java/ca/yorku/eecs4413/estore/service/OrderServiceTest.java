package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;

/** Purchase history, with the order DAO mocked. */
class OrderServiceTest {

    private OrderDao orderDao;
    private OrderService service;

    private static Order order(long id, long userId, String status) {
        BigDecimal subtotal = new BigDecimal("100.00");
        BigDecimal tax = new BigDecimal("13.00");
        return new Order(id, userId, status, subtotal, tax, BigDecimal.ZERO, subtotal.add(tax),
                "Sam Lee", "12 Maple Ave", "Toronto", "ON", "Canada", "M4B 1B3", null,
                "VISA", "4242", "PAY-1", Instant.parse("2026-11-01T10:00:00Z"));
    }

    private static final OrderItem LINE = new OrderItem(1L, 5L, 9L, "Stratocaster", new BigDecimal("50.00"), 2);

    @BeforeEach
    void setUp() {
        orderDao = mock(OrderDao.class);
        service = new OrderService(orderDao);
    }

    @Test
    void historyPagesWithOffsetAndAttachesLines() {
        when(orderDao.findByUserId(2L, 20, 40)).thenReturn(List.of(order(5L, 2L, "PAID")));
        when(orderDao.countByUserId(2L)).thenReturn(41L);
        when(orderDao.findLines(5L)).thenReturn(List.of(LINE));

        PageResult<OrderDetails> page = service.purchaseHistory(2L, 2, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).lines()).containsExactly(LINE);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.totalElements()).isEqualTo(41);
        assertThat(page.totalPages()).isEqualTo(3);
        verify(orderDao).findByUserId(2L, 20, 40);
    }

    @Test
    void emptyHistoryHasZeroPages() {
        when(orderDao.findByUserId(2L, 20, 0)).thenReturn(List.of());

        PageResult<OrderDetails> page = service.purchaseHistory(2L, 0, 20);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalPages()).isZero();
    }

    @Test
    void badPagingIsRejected() {
        assertThatThrownBy(() -> service.purchaseHistory(2L, -1, 20))
                .isInstanceOf(BadRequestException.class).hasMessage("page: must be 0 or more");
        assertThatThrownBy(() -> service.purchaseHistory(2L, 0, 0))
                .isInstanceOf(BadRequestException.class).hasMessage("size: must be between 1 and 100");
        assertThatThrownBy(() -> service.purchaseHistory(2L, 0, 101))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void pageSoLargeTheOffsetOverflowsIsRejected() {
        assertThatThrownBy(() -> service.purchaseHistory(2L, Integer.MAX_VALUE, 100))
                .isInstanceOf(BadRequestException.class).hasMessage("page: is too large");
    }

    @Test
    void ownOrderIsReturnedWithLines() {
        when(orderDao.findById(5L)).thenReturn(Optional.of(order(5L, 2L, "PAID")));
        when(orderDao.findLines(5L)).thenReturn(List.of(LINE));

        OrderDetails details = service.customerOrder(2L, 5L);

        assertThat(details.order().id()).isEqualTo(5L);
        assertThat(details.lines()).containsExactly(LINE);
    }

    @Test
    void someoneElsesOrderLooksMissing() {
        when(orderDao.findById(5L)).thenReturn(Optional.of(order(5L, 3L, "PAID")));

        assertThatThrownBy(() -> service.customerOrder(2L, 5L))
                .isInstanceOf(NotFoundException.class).hasMessage("Order 5 not found");
    }

    @Test
    void deniedPaymentAttemptLooksMissing() {
        when(orderDao.findById(5L)).thenReturn(Optional.of(order(5L, 2L, "PAYMENT_DENIED")));

        assertThatThrownBy(() -> service.customerOrder(2L, 5L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void unknownOrderIsNotFound() {
        when(orderDao.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.customerOrder(2L, 5L)).isInstanceOf(NotFoundException.class);
    }
}
