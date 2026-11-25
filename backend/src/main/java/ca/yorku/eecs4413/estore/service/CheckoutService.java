package ca.yorku.eecs4413.estore.service;

import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.dao.InventoryLogDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.dao.OrderDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.InventoryLogEntry;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.Order;
import ca.yorku.eecs4413.estore.model.OrderItem;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;

/**
 * Checkout (C29, C33–C44): a Facade that turns the signed-in customer's cart into a paid order
 * in one call. Everything happens in one database transaction:
 *
 * <ol>
 * <li>Re-check the cart against stock ({@link CartService#checkStockForCheckout}).</li>
 * <li>Pick the shipping address and card: the saved defaults, or ones typed in for this order.</li>
 * <li>Reserve the stock with a guarded update, so two shoppers can't both pay for the last unit.</li>
 * <li>Call the payment service. If it declines, throw {@link PaymentDeniedException}: the
 *     transaction rolls back, so the stock is put back, nothing is saved and the cart is kept
 *     for another try (C43, C44).</li>
 * <li>If it approves: save the order and its lines, log a {@code SALE} for each product, and
 *     empty the cart (C39–C42).</li>
 * </ol>
 *
 * <p>The payment call is made while the transaction is open, so the reserved rows stay locked
 * for at most the gateway's short timeout. If the database fails after an approval, the mock
 * charge is not reversed; a real gateway would need a refund call there.
 */
@Service
public class CheckoutService {

    private final CartService cartService;
    private final CartDao cartDao;
    private final ItemDao itemDao;
    private final OrderDao orderDao;
    private final InventoryLogDao inventoryLogDao;
    private final UserDao userDao;
    private final AddressDao addressDao;
    private final PaymentMethodDao paymentMethodDao;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    @Autowired
    public CheckoutService(CartService cartService, CartDao cartDao, ItemDao itemDao, OrderDao orderDao,
            InventoryLogDao inventoryLogDao, UserDao userDao, AddressDao addressDao,
            PaymentMethodDao paymentMethodDao, PaymentGateway paymentGateway) {
        this(cartService, cartDao, itemDao, orderDao, inventoryLogDao, userDao, addressDao, paymentMethodDao,
                paymentGateway, Clock.systemDefaultZone());
    }

    /** Lets tests fix "today", for the card expiry checks. */
    CheckoutService(CartService cartService, CartDao cartDao, ItemDao itemDao, OrderDao orderDao,
            InventoryLogDao inventoryLogDao, UserDao userDao, AddressDao addressDao,
            PaymentMethodDao paymentMethodDao, PaymentGateway paymentGateway, Clock clock) {
        this.cartService = cartService;
        this.cartDao = cartDao;
        this.itemDao = itemDao;
        this.orderDao = orderDao;
        this.inventoryLogDao = inventoryLogDao;
        this.userDao = userDao;
        this.addressDao = addressDao;
        this.paymentMethodDao = paymentMethodDao;
        this.paymentGateway = paymentGateway;
        this.clock = clock;
    }

    /**
     * What the checkout page shows before the order is confirmed: the cart, its tax and total,
     * and the saved address and card to pre-load (C33, C34). Changes nothing.
     *
     * @throws ConflictException   CART_EMPTY
     * @throws OutOfStockException if any line can't be bought as it is
     */
    public CheckoutPreview preview(long userId) {
        CartView cart = cartService.checkStockForCheckout(userId);
        return new CheckoutPreview(cart, OrderTotals.of(cart.total()),
                addressDao.findDefault(userId, "SHIPPING").orElse(null),
                paymentMethodDao.findDefault(userId).orElse(null));
    }

    /**
     * Places the order for everything in the cart ("Confirm order", C37).
     *
     * @return the saved order, for the order summary page (C39)
     * @throws ConflictException           CART_EMPTY
     * @throws OutOfStockException         if any line can't be bought, checked again at the moment of buying
     * @throws BadRequestException         if there is no saved address or card to use, the card has expired,
     *                                     or a typed card has no CVV
     * @throws PaymentDeniedException      if the card is declined; nothing is saved
     * @throws PaymentUnavailableException if the payment service can't be reached; nothing is saved
     */
    @Transactional
    public OrderDetails checkout(long userId, CheckoutDetails details) {
        CartView cart = cartService.checkStockForCheckout(userId);
        OrderTotals totals = OrderTotals.of(cart.total());
        Address ship = shippingAddress(userId, details.shippingAddress());
        Charge charge = charge(userId, details.card(), totals);

        int[] stockAfter = reserveStock(cart);

        PaymentResult payment = paymentGateway.authorize(charge.request());
        if (!payment.approved()) {
            throw new PaymentDeniedException();
        }

        long orderId = orderDao.insert(new Order(null, userId, "PAID",
                totals.subtotal(), totals.tax(), totals.shippingCost(), totals.total(),
                ship.fullName(), ship.street(), ship.city(), ship.province(), ship.country(), ship.postalCode(),
                ship.phone(), charge.brand(), charge.last4(), payment.reference(), null));
        for (int i = 0; i < cart.lines().size(); i++) {
            CartLine line = cart.lines().get(i);
            Item item = line.item();
            orderDao.insertLine(new OrderItem(null, orderId, item.id(), item.name(), item.price(), line.quantity()));
            inventoryLogDao.insert(new InventoryLogEntry(null, item.id(), -line.quantity(), stockAfter[i], "SALE",
                    orderId, null, null, null));
        }
        cartDao.clear(userId);

        Order saved = orderDao.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order " + orderId + " vanished after insert"));
        return new OrderDetails(saved, orderDao.findLines(orderId));
    }

    /** The card to charge, with what the order keeps of it (brand and last 4 only). */
    private record Charge(String brand, String last4, PaymentRequest request) {
    }

    /**
     * Takes each line's quantity off the shelf with a single guarded UPDATE, so stock can't go
     * below 0 even if another order is placed at the same moment. If any line no longer fits,
     * every short line is reported and the transaction rolls back the ones already taken.
     *
     * @return the stock left after each line, in cart order
     */
    private int[] reserveStock(CartView cart) {
        int[] after = new int[cart.lines().size()];
        List<StockProblem> problems = new ArrayList<>();
        for (int i = 0; i < cart.lines().size(); i++) {
            CartLine line = cart.lines().get(i);
            long itemId = line.item().id();
            Integer left = itemDao.adjustQuantity(itemId, -line.quantity()).orElse(null);
            if (left == null) {
                // Someone bought it since the check above: report what's left now.
                int available = itemDao.findActiveById(itemId).map(Item::quantity).orElse(0);
                problems.add(new StockProblem(itemId, line.item().name(), line.quantity(), available, false));
            } else {
                after[i] = left;
            }
        }
        if (!problems.isEmpty()) {
            throw new OutOfStockException(problems);
        }
        return after;
    }

    /** The typed address for this order only, or the saved default shipping address (C34, C36). */
    private Address shippingAddress(long userId, AddressDetails typed) {
        if (typed != null) {
            return AddressRules.toDefaultAddress(null, userId, "SHIPPING", typed, ownName(userId));
        }
        return addressDao.findDefault(userId, "SHIPPING")
                .orElseThrow(() -> CardRules.invalid("shippingAddress",
                        "is required: you have no saved shipping address"));
    }

    /** The typed card for this order only, or the saved default card, charged by its token (C33, C36). */
    private Charge charge(long userId, CardDetails typed, OrderTotals totals) {
        YearMonth thisMonth = YearMonth.now(clock);
        if (typed != null) {
            if (typed.cvv() == null || typed.cvv().isBlank()) {
                throw CardRules.invalid("paymentMethod.cvv", "is required at checkout");
            }
            CardRules.CheckedCard card = CardRules.check(typed, thisMonth);
            return new Charge(card.brand(), card.last4(), PaymentRequest.typedCard(card.cardHolder(),
                    typed.cardNumber(), typed.expiry(), typed.cvv(), totals.total()));
        }
        PaymentMethod saved = paymentMethodDao.findDefault(userId)
                .orElseThrow(() -> CardRules.invalid("paymentMethod", "is required: you have no saved card"));
        if (YearMonth.of(saved.expYear(), saved.expMonth()).isBefore(thisMonth)) {
            throw CardRules.invalid("paymentMethod", "your saved card has expired; enter a new card");
        }
        return new Charge(saved.cardBrand(), saved.cardLast4(),
                PaymentRequest.savedCard(saved.cardHolder(), saved.token(), totals.total()));
    }

    private String ownName(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("Account " + userId + " not found"));
        return user.firstName() + " " + user.lastName();
    }
}
