package ca.yorku.eecs4413.estore.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.YearMonth;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.User;

/** Identity component: creating customer accounts, signing in and finding the signed-in user. */
@Service
public class IdentityService {

    /** BCrypt only looks at the first 72 bytes of a password, so longer ones are refused. */
    static final int MAX_PASSWORD_BYTES = 72;

    /** The same message for an unknown email and a wrong password, so neither is revealed. */
    static final String BAD_LOGIN_MESSAGE = "Incorrect email or password";

    private final UserDao userDao;
    private final AddressDao addressDao;
    private final PaymentMethodDao paymentMethodDao;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final Clock clock;

    /**
     * Checked against when the email is unknown, so a login for a missing account takes as
     * long as one with a wrong password and the timing doesn't reveal which emails exist.
     */
    private final String dummyHash;

    @Autowired
    public IdentityService(UserDao userDao, AddressDao addressDao, PaymentMethodDao paymentMethodDao,
            PasswordEncoder passwordEncoder, TokenService tokenService) {
        this(userDao, addressDao, paymentMethodDao, passwordEncoder, tokenService, Clock.systemDefaultZone());
    }

    /** Lets tests fix "today", for the card expiry check. */
    IdentityService(UserDao userDao, AddressDao addressDao, PaymentMethodDao paymentMethodDao,
            PasswordEncoder passwordEncoder, TokenService tokenService, Clock clock) {
        this.userDao = userDao;
        this.addressDao = addressDao;
        this.paymentMethodDao = paymentMethodDao;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("no-such-account");
    }

    /**
     * Checks an email and password (C04) and returns a session with a signed token.
     *
     * @throws UnauthorizedException {@code INVALID_CREDENTIALS} if the email is unknown or the
     *                               password is wrong; the message never says which
     */
    public Session login(String email, String password) {
        Optional<User> found = userDao.findByEmail(email.trim().toLowerCase(Locale.ROOT));
        boolean passwordMatches = passwordEncoder.matches(password,
                found.map(User::passwordHash).orElse(dummyHash));
        if (found.isEmpty() || !passwordMatches) {
            throw new UnauthorizedException("INVALID_CREDENTIALS", BAD_LOGIN_MESSAGE);
        }
        User user = found.get();
        return new Session(user, tokenService.issue(user), tokenService.validFor());
    }

    /**
     * The signed-in user's current details, read fresh from the database.
     *
     * @throws UnauthorizedException if the account no longer exists (e.g. deleted after sign-in)
     */
    public User currentUser(long userId) {
        return userDao.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Sign in to continue"));
    }

    /**
     * Creates a customer account, plus their default shipping address, billing address and card
     * if given, in one transaction: if any part fails, nothing is saved. Does not sign the
     * customer in.
     *
     * @return the saved user
     * @throws ConflictException   {@code EMAIL_TAKEN} if the email already has an account
     * @throws BadRequestException if the password is too long or the card is invalid or expired
     */
    @Transactional
    public User register(NewCustomer customer) {
        // Check everything before writing anything.
        if (customer.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw CardRules.invalid("password", "must be at most " + MAX_PASSWORD_BYTES + " bytes");
        }
        CardRules.CheckedCard card = customer.paymentMethod() == null ? null
                : CardRules.check(customer.paymentMethod(), YearMonth.now(clock));

        String email = customer.email().trim().toLowerCase(Locale.ROOT);
        if (userDao.findByEmail(email).isPresent()) {
            throw emailTaken();
        }

        String firstName = customer.firstName().trim();
        String lastName = customer.lastName().trim();
        long userId;
        try {
            userId = userDao.insert(new User(null, email, passwordEncoder.encode(customer.password()),
                    firstName, lastName, AddressRules.blankToNull(customer.phone()), "CUSTOMER", null, null));
        } catch (DuplicateKeyException e) {
            // Someone registered the same email between the check above and this insert.
            throw emailTaken();
        }

        String ownName = firstName + " " + lastName;
        if (customer.shippingAddress() != null) {
            addressDao.insert(AddressRules.toDefaultAddress(null, userId, "SHIPPING", customer.shippingAddress(),
                    ownName));
        }
        if (customer.billingAddress() != null) {
            addressDao.insert(AddressRules.toDefaultAddress(null, userId, "BILLING", customer.billingAddress(),
                    ownName));
        }
        if (card != null) {
            paymentMethodDao.insert(card.toPaymentMethod(userId));
        }

        return userDao.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User " + userId + " vanished after insert"));
    }

    private static ConflictException emailTaken() {
        return new ConflictException("EMAIL_TAKEN", "An account with this email already exists");
    }
}
