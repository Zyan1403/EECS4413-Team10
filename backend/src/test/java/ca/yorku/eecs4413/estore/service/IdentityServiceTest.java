package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;

/** Registration and login rules, with the DAOs mocked so no database is needed. "Today" is fixed at 21 Nov 2026. */
class IdentityServiceTest {

    private static final Clock NOV_2026 = Clock.fixed(Instant.parse("2026-11-21T12:00:00Z"), ZoneOffset.UTC);
    private static final AddressDetails HOME =
            new AddressDetails(null, "4700 Keele St", "Toronto", "ON", null, "M3J 1P3", null);
    private static final CardDetails VISA = new CardDetails("Ada Lovelace", "4242 4242 4242 4242", "08/28", "123");

    private UserDao userDao;
    private AddressDao addressDao;
    private PaymentMethodDao paymentMethodDao;
    private PasswordEncoder passwordEncoder;
    private TokenService tokenService;
    private IdentityService service;

    @BeforeEach
    void setUp() {
        userDao = mock(UserDao.class);
        addressDao = mock(AddressDao.class);
        paymentMethodDao = mock(PaymentMethodDao.class);
        passwordEncoder = new BCryptPasswordEncoder(4); // low cost keeps the tests fast
        tokenService = mock(TokenService.class);
        when(tokenService.issue(any())).thenReturn("signed.jwt.token");
        when(tokenService.validFor()).thenReturn(Duration.ofHours(2));
        service = new IdentityService(userDao, addressDao, paymentMethodDao, passwordEncoder, tokenService, NOV_2026);

        when(userDao.findByEmail(any())).thenReturn(Optional.empty());
        when(userDao.insert(any())).thenReturn(7L);
        when(userDao.findById(7L)).thenReturn(Optional.of(
                new User(7L, "ada@example.com", "hash", "Ada", "Lovelace", null, "CUSTOMER", Instant.now(), Instant.now())));
    }

    private static NewCustomer ada(AddressDetails shipping, CardDetails card) {
        return new NewCustomer(" Ada ", "Lovelace", " Ada@Example.COM ", "correct horse", "", shipping, null, card);
    }

    @Test
    void savesCustomerWithLowercasedEmailAndHashedPassword() {
        User saved = service.register(ada(null, null));

        ArgumentCaptor<User> user = ArgumentCaptor.forClass(User.class);
        verify(userDao).insert(user.capture());
        assertThat(user.getValue().email()).isEqualTo("ada@example.com");
        assertThat(user.getValue().firstName()).isEqualTo("Ada");
        assertThat(user.getValue().role()).isEqualTo("CUSTOMER");
        assertThat(user.getValue().phone()).isNull();
        assertThat(user.getValue().passwordHash()).isNotEqualTo("correct horse").startsWith("$2a$");
        assertThat(passwordEncoder.matches("correct horse", user.getValue().passwordHash())).isTrue();
        assertThat(saved.id()).isEqualTo(7L);
        verifyNoInteractions(addressDao, paymentMethodDao);
    }

    @Test
    void savesShippingAddressAsDefaultWithNameAndCountryFilledIn() {
        service.register(ada(HOME, null));

        ArgumentCaptor<Address> address = ArgumentCaptor.forClass(Address.class);
        verify(addressDao).insert(address.capture());
        Address a = address.getValue();
        assertThat(a.userId()).isEqualTo(7L);
        assertThat(a.kind()).isEqualTo("SHIPPING");
        assertThat(a.isDefault()).isTrue();
        assertThat(a.fullName()).isEqualTo("Ada Lovelace");
        assertThat(a.country()).isEqualTo("Canada");
        assertThat(a.postalCode()).isEqualTo("M3J 1P3");
    }

    @Test
    void savesBillingAddressAsDefaultNextToShipping() {
        AddressDetails office = new AddressDetails("Ada L.", "1 Yonge St", "Toronto", "ON", null, "M5E 1W7", null);
        service.register(new NewCustomer("Ada", "Lovelace", "ada@example.com", "correct horse", null, HOME, office,
                null));

        ArgumentCaptor<Address> address = ArgumentCaptor.forClass(Address.class);
        verify(addressDao, org.mockito.Mockito.times(2)).insert(address.capture());
        Address shipping = address.getAllValues().get(0);
        Address billing = address.getAllValues().get(1);
        assertThat(shipping.kind()).isEqualTo("SHIPPING");
        assertThat(shipping.street()).isEqualTo("4700 Keele St");
        assertThat(billing.kind()).isEqualTo("BILLING");
        assertThat(billing.isDefault()).isTrue();
        assertThat(billing.userId()).isEqualTo(7L);
        assertThat(billing.fullName()).isEqualTo("Ada L.");
        assertThat(billing.street()).isEqualTo("1 Yonge St");
    }

    @Test
    void savesOnlyBrandLast4AndExpiryOfTheCard() {
        service.register(ada(null, VISA));

        ArgumentCaptor<PaymentMethod> card = ArgumentCaptor.forClass(PaymentMethod.class);
        verify(paymentMethodDao).insert(card.capture());
        PaymentMethod c = card.getValue();
        assertThat(c.cardBrand()).isEqualTo("VISA");
        assertThat(c.cardLast4()).isEqualTo("4242");
        assertThat(c.expMonth()).isEqualTo(8);
        assertThat(c.expYear()).isEqualTo(2028);
        assertThat(c.isDefault()).isTrue();
        assertThat(c.token()).startsWith("tok_").doesNotContain("4242424242424242");
    }

    @Test
    void cardExpiringThisMonthIsStillAccepted() {
        service.register(ada(null, new CardDetails("Ada", "4242424242424242", "11/26", null)));

        verify(paymentMethodDao).insert(any());
    }

    @Test
    void expiredCardIsRejectedBeforeAnythingIsSaved() {
        NewCustomer customer = ada(HOME, new CardDetails("Ada", "4242424242424242", "10/26", null));

        assertThatThrownBy(() -> service.register(customer))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.expiry: must not be in the past");
        verify(userDao, never()).insert(any());
    }

    @Test
    void malformedCardNumberIsRejected() {
        NewCustomer customer = ada(null, new CardDetails("Ada", "4242-4242", "08/28", null));

        assertThatThrownBy(() -> service.register(customer))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("paymentMethod.cardNumber");
        verify(userDao, never()).insert(any());
    }

    @Test
    void passwordOver72BytesIsRejected() {
        // 40 characters, but 80 bytes in UTF-8
        NewCustomer customer = new NewCustomer("Ada", "Lovelace", "ada@example.com", "é".repeat(40), null, null, null, null);

        assertThatThrownBy(() -> service.register(customer))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("password");
    }

    @Test
    void existingEmailIsEmailTaken() {
        when(userDao.findByEmail("ada@example.com")).thenReturn(Optional.of(
                new User(1L, "ada@example.com", "hash", "Ada", "L", null, "CUSTOMER", null, null)));

        assertThatThrownBy(() -> service.register(ada(null, null)))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).code()).isEqualTo("EMAIL_TAKEN"));
        verify(userDao, never()).insert(any());
    }

    @Test
    void duplicateKeyFromTheDatabaseIsEmailTaken() {
        when(userDao.insert(any())).thenThrow(new DuplicateKeyException("users_email_unique"));

        assertThatThrownBy(() -> service.register(ada(HOME, VISA)))
                .isInstanceOf(ConflictException.class)
                .satisfies(e -> assertThat(((ConflictException) e).code()).isEqualTo("EMAIL_TAKEN"));
        verifyNoInteractions(addressDao, paymentMethodDao);
    }

    @Test
    void cardBrandComesFromLeadingDigits() {
        assertThat(CardRules.cardBrand("4111111111111111")).isEqualTo("VISA");
        assertThat(CardRules.cardBrand("5555555555554444")).isEqualTo("MASTERCARD");
        assertThat(CardRules.cardBrand("2223003122003222")).isEqualTo("MASTERCARD");
        assertThat(CardRules.cardBrand("378282246310005")).isEqualTo("AMEX");
        assertThat(CardRules.cardBrand("6011111111111117")).isEqualTo("DISCOVER");
        assertThat(CardRules.cardBrand("3056930009020004")).isEqualTo("OTHER");
    }

    // ---- login and currentUser ----

    private User savedAda() {
        return new User(7L, "ada@example.com", passwordEncoder.encode("correct horse"), "Ada", "Lovelace",
                null, "CUSTOMER", null, null);
    }

    @Test
    void loginWithRightPasswordReturnsSessionWithToken() {
        when(userDao.findByEmail("ada@example.com")).thenReturn(Optional.of(savedAda()));

        Session session = service.login(" ADA@example.com ", "correct horse");

        assertThat(session.user().id()).isEqualTo(7L);
        assertThat(session.token()).isEqualTo("signed.jwt.token");
        assertThat(session.validFor()).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void loginWithWrongPasswordIsInvalidCredentials() {
        when(userDao.findByEmail("ada@example.com")).thenReturn(Optional.of(savedAda()));

        assertThatThrownBy(() -> service.login("ada@example.com", "wrong password"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Incorrect email or password")
                .satisfies(e -> assertThat(((UnauthorizedException) e).code()).isEqualTo("INVALID_CREDENTIALS"));
        verify(tokenService, never()).issue(any());
    }

    @Test
    void loginWithUnknownEmailGivesTheSameError() {
        assertThatThrownBy(() -> service.login("nobody@example.com", "correct horse"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Incorrect email or password")
                .satisfies(e -> assertThat(((UnauthorizedException) e).code()).isEqualTo("INVALID_CREDENTIALS"));
        verify(tokenService, never()).issue(any());
    }

    @Test
    void currentUserReadsTheUserFromTheDatabase() {
        assertThat(service.currentUser(7L).email()).isEqualTo("ada@example.com");
    }

    @Test
    void currentUserForADeletedAccountIsUnauthorized() {
        assertThatThrownBy(() -> service.currentUser(99L))
                .isInstanceOf(UnauthorizedException.class)
                .satisfies(e -> assertThat(((UnauthorizedException) e).code()).isEqualTo("UNAUTHORIZED"));
    }
}
