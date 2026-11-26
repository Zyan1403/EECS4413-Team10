package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.CheckoutSignUpService.CheckoutSignUp;

/** Creating an account at checkout (C31, C32), with the other services mocked. */
class CheckoutSignUpServiceTest {

    private static final AddressDetails HOME =
            new AddressDetails(null, "4700 Keele St", "Toronto", "ON", null, "M3J 1P3", null);
    private static final AddressDetails OFFICE =
            new AddressDetails(null, "1 Yonge St", "Toronto", "ON", null, "M5E 1W7", null);
    private static final User ADA = new User(7L, "ada@example.com", "hash", "Ada", "Lovelace", null, "CUSTOMER",
            null, null);
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Guitar",
            new Category(1L, null, "Guitars", "guitars", 1), "Fender", null, new BigDecimal("1099.99"), 4,
            "/images/GTR-001.jpg");
    private static final List<GuestCartLine> GUEST_CART = List.of(new GuestCartLine(1L, 2));

    private IdentityService identityService;
    private CartService cartService;
    private TokenService tokenService;
    private CheckoutSignUpService service;

    @BeforeEach
    void setUp() {
        identityService = mock(IdentityService.class);
        cartService = mock(CartService.class);
        tokenService = mock(TokenService.class);
        service = new CheckoutSignUpService(identityService, cartService, tokenService);

        when(identityService.register(any())).thenReturn(ADA);
        when(cartService.mergeGuestCart(anyLong(), any())).thenReturn(new CartView(List.of(new CartLine(GUITAR, 2))));
        when(tokenService.issue(ADA)).thenReturn("signed.jwt.token");
        when(tokenService.validFor()).thenReturn(Duration.ofHours(2));
    }

    private static NewCustomer ada(AddressDetails shipping, AddressDetails billing) {
        return new NewCustomer("Ada", "Lovelace", "ada@example.com", "correct horse", null, shipping, billing, null);
    }

    @Test
    void createsTheAccountThenMovesTheGuestCartIntoItAndSignsIn() {
        NewCustomer customer = ada(HOME, OFFICE);

        CheckoutSignUp result = service.signUp(customer, GUEST_CART);

        InOrder order = inOrder(identityService, cartService);
        order.verify(identityService).register(customer);
        order.verify(cartService).mergeGuestCart(7L, GUEST_CART);
        assertThat(result.session().user()).isEqualTo(ADA);
        assertThat(result.session().token()).isEqualTo("signed.jwt.token");
        assertThat(result.session().validFor()).isEqualTo(Duration.ofHours(2));
        assertThat(result.cart().lines()).singleElement()
                .satisfies(line -> assertThat(line.quantity()).isEqualTo(2));
    }

    @Test
    void anEmptyGuestCartStillCreatesTheAccount() {
        when(cartService.mergeGuestCart(anyLong(), any())).thenReturn(new CartView(List.of()));

        CheckoutSignUp result = service.signUp(ada(HOME, OFFICE), List.of());

        verify(identityService).register(any());
        assertThat(result.cart().lines()).isEmpty();
    }

    @Test
    void shippingAddressIsRequired() {
        assertThatThrownBy(() -> service.signUp(ada(null, OFFICE), GUEST_CART))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("shippingAddress: is required");
        verifyNoInteractions(identityService, cartService, tokenService);
    }

    @Test
    void billingAddressIsRequired() {
        assertThatThrownBy(() -> service.signUp(ada(HOME, null), GUEST_CART))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("billingAddress: is required");
        verifyNoInteractions(identityService, cartService, tokenService);
    }

    @Test
    void takenEmailMovesNoCartAndSignsNobodyIn() {
        when(identityService.register(any()))
                .thenThrow(new ConflictException("EMAIL_TAKEN", "An account with this email already exists"));

        assertThatThrownBy(() -> service.signUp(ada(HOME, OFFICE), GUEST_CART))
                .isInstanceOf(ConflictException.class);
        verify(cartService, never()).mergeGuestCart(anyLong(), any());
        verify(tokenService, never()).issue(any());
    }

    /** Spring rolls back on a RuntimeException, so the new account is not kept either. */
    @Test
    void failedCartMoveFailsTheWholeSignUp() {
        when(cartService.mergeGuestCart(anyLong(), any())).thenThrow(new IllegalStateException("db down"));

        assertThatThrownBy(() -> service.signUp(ada(HOME, OFFICE), GUEST_CART))
                .isInstanceOf(IllegalStateException.class);
        verify(tokenService, never()).issue(any());
    }

    @Test
    void signUpIsOneTransaction() throws NoSuchMethodException {
        assertThat(CheckoutSignUpService.class.getMethod("signUp", NewCustomer.class, List.class)
                .isAnnotationPresent(org.springframework.transaction.annotation.Transactional.class)).isTrue();
    }
}
