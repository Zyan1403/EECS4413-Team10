package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.CartDao;
import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.CartItem;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;

/** Tests the cart rules with the DAOs mocked, so no database is needed. */
class CartServiceTest {

    private static final long USER = 2L;

    /** 4 in stock at 1099.99. */
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            new Category(1L, null, "Guitars", "guitars", 1), "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.png");

    /** 10 in stock at 12.50. */
    private static final Item PICKS = new Item(2L, "ACC-001", "Pick pack", "12 medium picks",
            new Category(6L, null, "Pedals & Accessories", "accessories", 6), "Dunlop", "Tortex", new BigDecimal("12.50"), 10, "/images/ACC-001.png");

    /** Sold out. */
    private static final Item AMP = new Item(3L, "AMP-001", "Blues Junior", "Tube combo amp",
            new Category(5L, null, "Amps", "amps", 5), "Fender", "IV", new BigDecimal("899.00"), 0, "/images/AMP-001.png");

    private CartDao cartDao;
    private ItemDao itemDao;
    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartDao = mock(CartDao.class);
        itemDao = mock(ItemDao.class);
        cartService = new CartService(cartDao, itemDao);
        when(itemDao.findActiveById(anyLong())).thenReturn(Optional.empty());
        when(itemDao.findActiveById(1L)).thenReturn(Optional.of(GUITAR));
        when(itemDao.findActiveById(2L)).thenReturn(Optional.of(PICKS));
        when(itemDao.findActiveById(3L)).thenReturn(Optional.of(AMP));
        when(cartDao.findByUserId(USER)).thenReturn(List.of());
    }

    private void savedCart(CartItem... lines) {
        when(cartDao.findByUserId(USER)).thenReturn(List.of(lines));
    }

    private static CartItem saved(long itemId, int quantity) {
        return new CartItem(USER, itemId, quantity, Instant.parse("2026-11-20T10:00:00Z"));
    }

    // --- view ---

    @Test
    void getCartPricesLinesFromTheLiveCatalog() {
        savedCart(saved(1L, 2), saved(2L, 3));

        CartView cart = cartService.getCart(USER);

        assertThat(cart.lines()).extracting(l -> l.item().id()).containsExactly(1L, 2L);
        assertThat(cart.lines().get(0).lineTotal()).isEqualByComparingTo("2199.98");
        assertThat(cart.itemCount()).isEqualTo(5);
        assertThat(cart.total()).isEqualByComparingTo("2237.48");
    }

    @Test
    void getCartLeavesOutHiddenProducts() {
        savedCart(saved(1L, 1), saved(99L, 5));

        CartView cart = cartService.getCart(USER);

        assertThat(cart.lines()).hasSize(1);
        assertThat(cart.total()).isEqualByComparingTo("1099.99");
    }

    @Test
    void emptyCartHasZeroTotal() {
        CartView cart = cartService.getCart(USER);

        assertThat(cart.lines()).isEmpty();
        assertThat(cart.itemCount()).isZero();
        assertThat(cart.total()).isEqualByComparingTo("0.00");
    }

    @Test
    void lineShowsNotEnoughStockWhenStockDroppedAfterAdding() {
        savedCart(saved(1L, 6));

        assertThat(cartService.getCart(USER).lines().get(0).enoughStock()).isFalse();
    }

    // --- add ---

    @Test
    void addItemAddsANewLine() {
        cartService.addItem(USER, 1L, 2);

        verify(cartDao).setQuantity(USER, 1L, 2);
    }

    @Test
    void addItemAddsToTheQuantityAlreadyInTheCart() {
        savedCart(saved(1L, 1));

        cartService.addItem(USER, 1L, 2);

        verify(cartDao).setQuantity(USER, 1L, 3);
    }

    @Test
    void addItemRejectsMoreThanIsInStock() {
        savedCart(saved(1L, 3));

        assertThatThrownBy(() -> cartService.addItem(USER, 1L, 2))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Only 4 of Stratocaster left in stock, and you already have 3 in your cart")
                .extracting(e -> ((ConflictException) e).code()).isEqualTo("OUT_OF_STOCK");
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void stockErrorSaysWhichLineAndHowManyAreLeft() {
        savedCart(saved(1L, 3));

        assertThatThrownBy(() -> cartService.addItem(USER, 1L, 2))
                .extracting(e -> ((OutOfStockException) e).problems())
                .isEqualTo(List.of(new StockProblem(1L, "Stratocaster", 5, 4, false)));
    }

    @Test
    void addingTooManyToAnEmptyCartDoesNotMentionTheCart() {
        assertThatThrownBy(() -> cartService.addItem(USER, 1L, 5))
                .hasMessage("Only 4 of Stratocaster left in stock");
    }

    @Test
    void addItemIgnoresOtherProductsAlreadyInTheCart() {
        savedCart(saved(2L, 5));

        cartService.addItem(USER, 1L, 2);

        verify(cartDao).setQuantity(USER, 1L, 2);
    }

    @Test
    void productThatSoldOutAfterAddingSaysOutOfStockWithoutMentioningTheCart() {
        savedCart(saved(3L, 1));

        assertThatThrownBy(() -> cartService.addItem(USER, 3L, 1))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Blues Junior is out of stock");
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void addItemRejectsASoldOutProduct() {
        assertThatThrownBy(() -> cartService.addItem(USER, 3L, 1))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Blues Junior is out of stock");
    }

    @Test
    void addItemRejectsAnUnknownOrHiddenProduct() {
        assertThatThrownBy(() -> cartService.addItem(USER, 99L, 1))
                .isInstanceOf(NotFoundException.class);
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    // --- change quantity ---

    @Test
    void changeQuantitySetsTheNewQuantity() {
        savedCart(saved(2L, 1));

        cartService.changeQuantity(USER, 2L, 7);

        verify(cartDao).setQuantity(USER, 2L, 7);
    }

    @Test
    void changeQuantityRejectsMoreThanIsInStock() {
        savedCart(saved(1L, 1));

        assertThatThrownBy(() -> cartService.changeQuantity(USER, 1L, 5))
                .isInstanceOf(ConflictException.class);
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void changeQuantityOfAProductNotInTheCartIs404() {
        assertThatThrownBy(() -> cartService.changeQuantity(USER, 1L, 1))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Item 1 is not in your cart");
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    // --- remove ---

    @Test
    void removeItemTakesTheLineOut() {
        when(cartDao.remove(USER, 1L)).thenReturn(true);

        cartService.removeItem(USER, 1L);

        verify(cartDao).remove(USER, 1L);
    }

    @Test
    void removeItemNotInTheCartIs404() {
        when(cartDao.remove(USER, 1L)).thenReturn(false);

        assertThatThrownBy(() -> cartService.removeItem(USER, 1L))
                .isInstanceOf(NotFoundException.class);
    }

    // --- guest cart ---

    @Test
    void guestCartIsPricedWithoutSavingAnything() {
        CartView cart = cartService.priceGuestCart(List.of(new GuestCartLine(2L, 2), new GuestCartLine(1L, 1)));

        assertThat(cart.lines()).extracting(l -> l.item().id()).containsExactly(2L, 1L);
        assertThat(cart.total()).isEqualByComparingTo("1124.99");
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    @Test
    void guestCartAddsTogetherLinesForTheSameProductAndSkipsHiddenOnes() {
        CartView cart = cartService.priceGuestCart(List.of(
                new GuestCartLine(2L, 1), new GuestCartLine(99L, 1), new GuestCartLine(2L, 2)));

        assertThat(cart.lines()).hasSize(1);
        assertThat(cart.lines().get(0).quantity()).isEqualTo(3);
    }

    @Test
    void guestCartKeepsLinesOverStockButFlagsThem() {
        CartView cart = cartService.priceGuestCart(List.of(new GuestCartLine(1L, 9)));

        assertThat(cart.lines().get(0).enoughStock()).isFalse();
    }

    // --- merge at sign-in ---

    @Test
    void mergeAddsGuestLinesToTheSavedCart() {
        savedCart(saved(2L, 1));

        cartService.mergeGuestCart(USER, List.of(new GuestCartLine(2L, 2), new GuestCartLine(1L, 1)));

        verify(cartDao).setQuantity(USER, 2L, 3);
        verify(cartDao).setQuantity(USER, 1L, 1);
    }

    @Test
    void mergeNeverGoesPastStockAndSkipsSoldOutOrHiddenProducts() {
        savedCart(saved(1L, 3));

        cartService.mergeGuestCart(USER, List.of(
                new GuestCartLine(1L, 5), new GuestCartLine(3L, 1), new GuestCartLine(99L, 1)));

        verify(cartDao).setQuantity(USER, 1L, 4);
        verify(cartDao, never()).setQuantity(eq(USER), eq(3L), anyInt());
        verify(cartDao, never()).setQuantity(eq(USER), eq(99L), anyInt());
    }

    @Test
    void mergeLeavesASavedLineAloneWhenItIsAlreadyAtStock() {
        savedCart(saved(1L, 4));

        cartService.mergeGuestCart(USER, List.of(new GuestCartLine(1L, 2)));

        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
    }

    // --- check before checkout (T30) ---

    @Test
    void checkoutCheckPassesWhenEveryLineIsInStock() {
        savedCart(saved(1L, 4), saved(2L, 1));

        CartView cart = cartService.checkStockForCheckout(USER);

        assertThat(cart.lines()).hasSize(2);
        assertThat(cart.total()).isEqualByComparingTo("4412.46");
    }

    @Test
    void checkoutCheckRejectsAnEmptyCart() {
        assertThatThrownBy(() -> cartService.checkStockForCheckout(USER))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Your cart is empty")
                .extracting(e -> ((ConflictException) e).code()).isEqualTo("CART_EMPTY");
    }

    @Test
    void checkoutCheckListsEveryShortLineNotJustTheFirst() {
        // guitar: 6 wanted, 4 left; picks fine; amp sold out
        savedCart(saved(1L, 6), saved(2L, 2), saved(3L, 1));

        assertThatThrownBy(() -> cartService.checkStockForCheckout(USER))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Not enough stock for 2 items in your cart: "
                        + "Only 4 of Stratocaster left in stock; Blues Junior is out of stock")
                .extracting(e -> ((OutOfStockException) e).problems())
                .isEqualTo(List.of(
                        new StockProblem(1L, "Stratocaster", 6, 4, false),
                        new StockProblem(3L, "Blues Junior", 1, 0, false)));
    }

    @Test
    void checkoutCheckReportsAHiddenProductInsteadOfDroppingIt() {
        Item hidden = new Item(9L, "KEY-009", "Old Keyboard", "Retired model",
                new Category(3L, null, "Keys & Pianos", "keys", 3), "Casio", "CT-1", new BigDecimal("199.00"), 5, null);
        when(itemDao.findById(9L)).thenReturn(Optional.of(hidden));
        savedCart(saved(1L, 1), saved(9L, 1));

        assertThatThrownBy(() -> cartService.checkStockForCheckout(USER))
                .isInstanceOf(OutOfStockException.class)
                .hasMessage("Old Keyboard is no longer available")
                .extracting(e -> ((OutOfStockException) e).problems())
                .isEqualTo(List.of(new StockProblem(9L, "Old Keyboard", 1, 0, true)));
    }

    @Test
    void checkoutCheckChangesNothing() {
        savedCart(saved(1L, 6));

        assertThatThrownBy(() -> cartService.checkStockForCheckout(USER)).isInstanceOf(OutOfStockException.class);
        verify(cartDao, never()).setQuantity(anyLong(), anyLong(), anyInt());
        verify(cartDao, never()).remove(anyLong(), anyLong());
    }
}
