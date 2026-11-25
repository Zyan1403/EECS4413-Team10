package ca.yorku.eecs4413.estore.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.CartItem;
import ca.yorku.eecs4413.estore.model.Item;

/**
 * Cart component (C22–C27, C29, C32, B04). A signed-in user's cart is saved in
 * {@code cart_items}. A guest's cart lives in the browser, and is only sent here to be
 * priced ({@link #priceGuestCart}) or merged at sign-in ({@link #mergeGuestCart}).
 *
 * <p>Prices and stock are always read live from the catalog. Adding or changing a quantity
 * is rejected if it is more than is in stock; checkout checks stock again with
 * {@link #checkStockForCheckout}, because it can drop between adding to the cart and paying.
 */
@Service
public class CartService {

    private final CartDao cartDao;
    private final ItemDao itemDao;

    public CartService(CartDao cartDao, ItemDao itemDao) {
        this.cartDao = cartDao;
        this.itemDao = itemDao;
    }

    /** The user's saved cart, oldest line first, priced from the live catalog (C23). */
    public CartView getCart(long userId) {
        List<CartLine> lines = new ArrayList<>();
        for (CartItem saved : cartDao.findByUserId(userId)) {
            itemDao.findActiveById(saved.itemId())
                    .ifPresent(item -> lines.add(new CartLine(item, saved.quantity())));
        }
        return new CartView(lines);
    }

    /**
     * Adds {@code quantity} of a product, on top of any already in the cart (C22).
     *
     * @throws NotFoundException if the product doesn't exist or is hidden
     * @throws ConflictException OUT_OF_STOCK if the new total is more than is in stock
     */
    @Transactional
    public CartView addItem(long userId, long itemId, int quantity) {
        Item item = activeItem(itemId);
        int inCart = savedQuantity(userId, itemId).orElse(0);
        int wanted = inCart + quantity;
        checkStock(item, wanted, inCart);
        cartDao.setQuantity(userId, itemId, wanted);
        return getCart(userId);
    }

    /**
     * Sets how many of a product are in the cart (C24).
     *
     * @throws NotFoundException if the product isn't in the cart, or is hidden
     * @throws ConflictException OUT_OF_STOCK if {@code quantity} is more than is in stock
     */
    @Transactional
    public CartView changeQuantity(long userId, long itemId, int quantity) {
        if (savedQuantity(userId, itemId).isEmpty()) {
            throw notInCart(itemId);
        }
        checkStock(activeItem(itemId), quantity, 0);
        cartDao.setQuantity(userId, itemId, quantity);
        return getCart(userId);
    }

    /**
     * Checks the whole saved cart against stock before an order is placed (C29). Checkout (T33)
     * calls this first; the cart page can call it too, before going to checkout. Unlike
     * {@link #getCart}, a product that has been hidden is reported, not quietly left out, so
     * nobody pays for a cart that is missing something they chose.
     *
     * <p>Stock can still drop between this check and payment, so placing the order must also
     * reduce stock with a guarded update ({@code ItemDao.adjustQuantity}) in its transaction.
     *
     * @return the cart, when every line can be bought
     * @throws ConflictException   CART_EMPTY if there is nothing in the cart
     * @throws OutOfStockException listing every line that asks for more than can be bought
     */
    public CartView checkStockForCheckout(long userId) {
        List<CartItem> saved = cartDao.findByUserId(userId);
        if (saved.isEmpty()) {
            throw new ConflictException("CART_EMPTY", "Your cart is empty");
        }
        List<CartLine> lines = new ArrayList<>();
        List<StockProblem> problems = new ArrayList<>();
        for (CartItem line : saved) {
            Optional<Item> item = itemDao.findActiveById(line.itemId());
            if (item.isEmpty()) {
                String name = itemDao.findById(line.itemId()).map(Item::name).orElse("Item " + line.itemId());
                problems.add(StockProblem.noLongerSold(line.itemId(), name, line.quantity()));
            } else if (line.quantity() > item.get().quantity()) {
                problems.add(StockProblem.tooMany(item.get(), line.quantity()));
            } else {
                lines.add(new CartLine(item.get(), line.quantity()));
            }
        }
        if (!problems.isEmpty()) {
            throw new OutOfStockException(problems);
        }
        return new CartView(lines);
    }

    /**
     * Takes a product out of the cart (C25).
     *
     * @throws NotFoundException if it wasn't in the cart
     */
    @Transactional
    public CartView removeItem(long userId, long itemId) {
        if (!cartDao.remove(userId, itemId)) {
            throw notInCart(itemId);
        }
        return getCart(userId);
    }

    /**
     * Prices a guest's cart from the live catalog, so a signed-out shopper sees the same cart
     * page and total (C22–C25). Nothing is saved. Lines for the same product are added
     * together, and products that no longer exist or are hidden are left out. Lines over the
     * current stock are kept, with {@link CartLine#enoughStock()} false, so the page can warn.
     */
    public CartView priceGuestCart(List<GuestCartLine> guestLines) {
        List<CartLine> lines = new ArrayList<>();
        combine(guestLines).forEach((itemId, quantity) -> itemDao.findActiveById(itemId)
                .ifPresent(item -> lines.add(new CartLine(item, quantity))));
        return new CartView(lines);
    }

    /**
     * Moves a guest's cart into the user's saved cart when they sign in or register at checkout
     * (C32). Quantities for a product already in the saved cart are added together, but never
     * past the stock available; products that are hidden, deleted or sold out are skipped. Never
     * fails because of stock, so signing in always works.
     */
    @Transactional
    public CartView mergeGuestCart(long userId, List<GuestCartLine> guestLines) {
        Map<Long, Integer> saved = new LinkedHashMap<>();
        cartDao.findByUserId(userId).forEach(line -> saved.put(line.itemId(), line.quantity()));

        combine(guestLines).forEach((itemId, quantity) -> itemDao.findActiveById(itemId).ifPresent(item -> {
            int inCart = saved.getOrDefault(itemId, 0);
            int merged = Math.min(inCart + quantity, item.quantity());
            if (merged > inCart) {
                cartDao.setQuantity(userId, itemId, merged);
            }
        }));
        return getCart(userId);
    }

    /** Adds together lines for the same product, keeping the order they were first seen in. */
    private static Map<Long, Integer> combine(List<GuestCartLine> lines) {
        Map<Long, Integer> combined = new LinkedHashMap<>();
        for (GuestCartLine line : lines) {
            combined.merge(line.itemId(), line.quantity(), Integer::sum);
        }
        return combined;
    }

    private Item activeItem(long itemId) {
        return itemDao.findActiveById(itemId)
                .orElseThrow(() -> new NotFoundException("Item " + itemId + " not found"));
    }

    private Optional<Integer> savedQuantity(long userId, long itemId) {
        return cartDao.findByUserId(userId).stream()
                .filter(line -> line.itemId() == itemId)
                .map(CartItem::quantity)
                .findFirst();
    }

    /**
     * Rejects {@code wanted} if it is more than is in stock. When some are already in the cart,
     * the message says so, since that's why a small "add 1" can fail.
     */
    private static void checkStock(Item item, int wanted, int alreadyInCart) {
        if (wanted <= item.quantity()) {
            return;
        }
        StockProblem problem = StockProblem.tooMany(item, wanted);
        String message = problem.describe();
        if (alreadyInCart > 0 && item.quantity() > 0) {
            message += ", and you already have " + alreadyInCart + " in your cart";
        }
        throw new OutOfStockException(message, List.of(problem));
    }

    private static NotFoundException notInCart(long itemId) {
        return new NotFoundException("Item " + itemId + " is not in your cart");
    }
}
