package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;

/**
 * Tests the checkout steps with every DAO, the cart service and the payment gateway mocked.
 * Rolling back on a denied payment is Spring's {@code @Transactional} job; here we check that
 * nothing is written after a denial, and that stock is reserved before the card is charged.
 */
class CheckoutServiceTest {

    private static final long USER = 2L;
    /** "Today" is 15 Nov 2026. */
    private static final Clock NOV_2026 = Clock.fixed(Instant.parse("2026-11-15T12:00:00Z"), ZoneOffset.UTC);

    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            GUITARS, "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.jpg");
    private static final Item PICKS = new Item(2L, "ACC-001", "Pick pack", "12 medium picks",
            GUITARS, "Dunlop", "Tortex", new BigDecimal("12.50"), 10, "/images/ACC-001.jpg");

    /** 2 guitars + 3 picks = 2237.48; 13% HST = 290.87; total 2528.35. */
    private static final CartView CART = new CartView(List.of(new CartLine(GUITAR, 2), new CartLine(PICKS, 3)));

    private static final User SAM = new User(USER, "sam@example.com", "hash", "Sam", "Lee", null, "CUSTOMER", null, null);
    private static final Address HOME = new Address(10L, USER, "SHIPPING", "Sam Lee", "12 Maple Ave", "Toronto",
            "ON", "Canada", "M4B 1B3", "416-555-0101", true, null);
    private static final PaymentMethod SAVED_CARD = new PaymentMethod(30L, USER, "Sam Lee", "VISA", "4242", 8, 2029,
            "tok_sam", null, true, null);
    private static final CardDetails TYPED_CARD = new CardDetails("Sam Lee", "5555 5555 5555 4444", "03/28", "123");
    private static final AddressDetails TYPED_ADDRESS = new AddressDetails(null, "4700 Keele St", "Toronto", "ON",
            null, "M3J 1P3", null);

    private CartService cartService;
    private CartDao cartDao;
    private ItemDao itemDao;
    private OrderDao orderDao;
    private InventoryLogDao inventoryLogDao;
    private UserDao userDao;
    private AddressDao addressDao;
    private PaymentMethodDao paymentMethodDao;
    private PaymentGateway paymentGateway;
    private CheckoutService checkout;

    @BeforeEach
    void setUp() {
        cartService = mock(CartService.class);
        cartDao = mock(CartDao.class);
        itemDao = mock(ItemDao.class);
        orderDao = mock(OrderDao.class);
        inventoryLogDao = mock(InventoryLogDao.class);
        userDao = mock(UserDao.class);
        addressDao = mock(AddressDao.class);
        paymentMethodDao = mock(PaymentMethodDao.class);
        paymentGateway = mock(PaymentGateway.class);
        checkout = new CheckoutService(cartService, cartDao, itemDao, orderDao, inventoryLogDao, userDao, addressDao,
                paymentMethodDao, paymentGateway, NOV_2026);

        when(cartService.checkStockForCheckout(USER)).thenReturn(CART);
        when(userDao.findById(USER)).thenReturn(Optional.of(SAM));
        when(addressDao.findDefault(USER, "SHIPPING")).thenReturn(Optional.of(HOME));
        when(paymentMethodDao.findDefault(USER)).thenReturn(Optional.of(SAVED_CARD));
        when(itemDao.adjustQuantity(1L, -2)).thenReturn(Optional.of(2));
        when(itemDao.adjustQuantity(2L, -3)).thenReturn(Optional.of(7));
        when(paymentGateway.authorize(any())).thenReturn(PaymentResult.approved("PAY-1234ABCD"));
        when(orderDao.insert(any())).thenAnswer(inv -> {
            lastInserted = inv.getArgument(0);
            return 50L;
        });
        when(orderDao.findById(50L)).thenAnswer(inv -> Optional.of(savedOrder()));
    }

    /** The order as the database would return it after the insert: with its id and timestamp. */
    private Order lastInserted;

    private Order savedOrder() {
        Order o = lastInserted;
        return new Order(50L, o.userId(), o.status(), o.subtotal(), o.tax(), o.shippingCost(), o.total(),
                o.shipFullName(), o.shipStreet(), o.shipCity(), o.shipProvince(), o.shipCountry(), o.shipPostalCode(),
                o.shipPhone(), o.cardBrand(), o.cardLast4(), o.paymentReference(), Instant.parse("2026-11-15T12:00:00Z"));
    }

    private Order insertedOrder() {
        ArgumentCaptor<Order> order = ArgumentCaptor.forClass(Order.class);
        verify(orderDao).insert(order.capture());
        return order.getValue();
    }

    private PaymentRequest charged() {
        ArgumentCaptor<PaymentRequest> request = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentGateway).authorize(request.capture());
        return request.getValue();
    }

    // --- approved ---

    @Test
    void approvedCheckoutWithSavedDetailsSavesAPaidOrder() {
        OrderDetails result = checkout.checkout(USER, CheckoutDetails.useSaved());

        Order o = insertedOrder();
        assertThat(o.status()).isEqualTo("PAID");
        assertThat(o.subtotal()).isEqualByComparingTo("2237.48");
        assertThat(o.tax()).isEqualByComparingTo("290.87");
        assertThat(o.shippingCost()).isEqualByComparingTo("0.00");
        assertThat(o.total()).isEqualByComparingTo("2528.35");
        assertThat(o.shipStreet()).isEqualTo("12 Maple Ave");
        assertThat(o.cardBrand()).isEqualTo("VISA");
        assertThat(o.cardLast4()).isEqualTo("4242");
        assertThat(o.paymentReference()).isEqualTo("PAY-1234ABCD");
        assertThat(result.order().id()).isEqualTo(50L);
    }

    @Test
    void savedCardIsChargedByItsTokenForTheTotalWithTax() {
        checkout.checkout(USER, CheckoutDetails.useSaved());

        PaymentRequest request = charged();
        assertThat(request.usesToken()).isTrue();
        assertThat(request.token()).isEqualTo("tok_sam");
        assertThat(request.cardNumber()).isNull();
        assertThat(request.amount()).isEqualByComparingTo("2528.35");
    }

    @Test
    void approvedCheckoutCopiesLinesLogsSalesAndEmptiesTheCart() {
        checkout.checkout(USER, CheckoutDetails.useSaved());

        verify(orderDao).insertLine(new OrderItem(null, 50L, 1L, "Stratocaster", new BigDecimal("1099.99"), 2));
        verify(orderDao).insertLine(new OrderItem(null, 50L, 2L, "Pick pack", new BigDecimal("12.50"), 3));
        verify(inventoryLogDao).insert(new InventoryLogEntry(null, 1L, -2, 2, "SALE", 50L, null, null, null));
        verify(inventoryLogDao).insert(new InventoryLogEntry(null, 2L, -3, 7, "SALE", 50L, null, null, null));
        verify(cartDao).clear(USER);
    }

    @Test
    void stockIsReservedBeforeTheCardIsCharged() {
        checkout.checkout(USER, CheckoutDetails.useSaved());

        InOrder order = inOrder(itemDao, paymentGateway, orderDao);
        order.verify(itemDao).adjustQuantity(1L, -2);
        order.verify(itemDao).adjustQuantity(2L, -3);
        order.verify(paymentGateway).authorize(any());
        order.verify(orderDao).insert(any());
    }

    @Test
    void temporaryAddressAndCardAreUsedForThisOrderOnly() {
        checkout.checkout(USER, new CheckoutDetails(TYPED_ADDRESS, TYPED_CARD));

        Order o = insertedOrder();
        assertThat(o.shipFullName()).isEqualTo("Sam Lee");
        assertThat(o.shipStreet()).isEqualTo("4700 Keele St");
        assertThat(o.shipCountry()).isEqualTo("Canada");
        assertThat(o.cardBrand()).isEqualTo("MASTERCARD");
        assertThat(o.cardLast4()).isEqualTo("4444");

        PaymentRequest request = charged();
        assertThat(request.usesToken()).isFalse();
        assertThat(request.cardNumber()).isEqualTo("5555555555554444");
        assertThat(request.expiry()).isEqualTo("03/28");
        assertThat(request.cvv()).isEqualTo("123");

        // Temporary details are not saved as the new defaults
        verify(addressDao, never()).insert(any());
        verify(paymentMethodDao, never()).insert(any());
    }

    // --- denied / unavailable ---

    @Test
    void deniedPaymentSavesNothingAndKeepsTheCart() {
        when(paymentGateway.authorize(any())).thenReturn(PaymentResult.denied());

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(PaymentDeniedException.class)
                .hasMessage("Credit Card Authorization Failed.");
        verify(orderDao, never()).insert(any());
        verify(orderDao, never()).insertLine(any());
        verify(inventoryLogDao, never()).insert(any());
        verify(cartDao, never()).clear(anyLong());
    }

    @Test
    void paymentServiceDownSavesNothing() {
        when(paymentGateway.authorize(any())).thenThrow(new PaymentUnavailableException());

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(PaymentUnavailableException.class);
        verify(orderDao, never()).insert(any());
        verify(cartDao, never()).clear(anyLong());
    }

    // --- stock ---

    @Test
    void cartProblemsFromTheStockCheckStopCheckoutBeforeAnything() {
        when(cartService.checkStockForCheckout(USER)).thenThrow(new OutOfStockException(
                List.of(new StockProblem(1L, "Stratocaster", 6, 4, false))));

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(OutOfStockException.class);
        verifyNoInteractions(paymentGateway, orderDao);
        verify(itemDao, never()).adjustQuantity(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void stockBoughtBySomeoneElseMeanwhileIsReportedAndTheCardIsNotCharged() {
        when(itemDao.adjustQuantity(1L, -2)).thenReturn(Optional.empty());
        when(itemDao.findActiveById(1L)).thenReturn(Optional.of(new Item(1L, "GTR-001", "Stratocaster", "",
                GUITARS, "Fender", "Player II", new BigDecimal("1099.99"), 1, null)));

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Only 1 of Stratocaster left in stock")
                .extracting(e -> ((OutOfStockException) e).problems())
                .isEqualTo(List.of(new StockProblem(1L, "Stratocaster", 2, 1, false)));
        verifyNoInteractions(paymentGateway);
        verify(orderDao, never()).insert(any());
    }

    // --- missing or invalid details (checked before stock is touched) ---

    @Test
    void noSavedAddressAndNoneTypedIs400() {
        when(addressDao.findDefault(USER, "SHIPPING")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("shippingAddress: is required: you have no saved shipping address");
        verify(itemDao, never()).adjustQuantity(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void noSavedCardAndNoneTypedIs400() {
        when(paymentMethodDao.findDefault(USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(BadRequestException.class)
                .hasMessageStartingWith("paymentMethod:");
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void expiredSavedCardIs400() {
        when(paymentMethodDao.findDefault(USER)).thenReturn(Optional.of(new PaymentMethod(30L, USER, "Sam Lee",
                "VISA", "4242", 10, 2026, "tok_sam", null, true, null)));

        assertThatThrownBy(() -> checkout.checkout(USER, CheckoutDetails.useSaved()))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod: your saved card has expired; enter a new card");
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void savedCardExpiringThisMonthStillWorks() {
        when(paymentMethodDao.findDefault(USER)).thenReturn(Optional.of(new PaymentMethod(30L, USER, "Sam Lee",
                "VISA", "4242", 11, 2026, "tok_sam", null, true, null)));

        checkout.checkout(USER, CheckoutDetails.useSaved());

        verify(paymentGateway, times(1)).authorize(any());
    }

    @Test
    void typedCardWithoutCvvIs400() {
        CardDetails noCvv = new CardDetails("Sam Lee", "4111111111111111", "03/28", null);

        assertThatThrownBy(() -> checkout.checkout(USER, new CheckoutDetails(null, noCvv)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.cvv: is required at checkout");
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void typedCardWithBlankCvvIs400() {
        CardDetails blankCvv = new CardDetails("Sam Lee", "4111111111111111", "03/28", "   ");

        assertThatThrownBy(() -> checkout.checkout(USER, new CheckoutDetails(null, blankCvv)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.cvv: is required at checkout");
        verifyNoInteractions(paymentGateway);
    }

    @Test
    void typedAddressForAnAccountThatNoLongerExistsIs404AndNothingIsCharged() {
        when(userDao.findById(USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> checkout.checkout(USER, new CheckoutDetails(TYPED_ADDRESS, null)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Account " + USER + " not found");
        verifyNoInteractions(paymentGateway);
        verify(orderDao, never()).insert(any());
    }

    @Test
    void expiredTypedCardIs400() {
        CardDetails expired = new CardDetails("Sam Lee", "4111111111111111", "10/26", "123");

        assertThatThrownBy(() -> checkout.checkout(USER, new CheckoutDetails(null, expired)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.expiry: must not be in the past");
        verifyNoInteractions(paymentGateway);
    }

    // --- totals and preview ---

    @Test
    void taxIsRoundedToTheCent() {
        // 12.50 * 0.13 = 1.625, rounds half up to 1.63
        OrderTotals totals = OrderTotals.of(new BigDecimal("12.50"));

        assertThat(totals.tax()).isEqualByComparingTo("1.63");
        assertThat(totals.total()).isEqualByComparingTo("14.13");
    }

    @Test
    void previewShowsTotalsAndSavedDetailsAndChangesNothing() {
        CheckoutPreview preview = checkout.preview(USER);

        assertThat(preview.totals().total()).isEqualByComparingTo("2528.35");
        assertThat(preview.savedShippingAddress()).isEqualTo(HOME);
        assertThat(preview.savedCard()).isEqualTo(SAVED_CARD);
        verifyNoInteractions(paymentGateway, orderDao, cartDao);
        verify(itemDao, never()).adjustQuantity(anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }
}
