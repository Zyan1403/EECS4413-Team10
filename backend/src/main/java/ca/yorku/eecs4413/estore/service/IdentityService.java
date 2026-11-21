package ca.yorku.eecs4413.estore.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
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
     * Creates a customer account, plus their default shipping address and card if given, in
     * one transaction: if any part fails, nothing is saved. Does not sign the customer in.
     *
     * @return the saved user
     * @throws ConflictException   {@code EMAIL_TAKEN} if the email already has an account
     * @throws BadRequestException if the password is too long or the card is invalid or expired
     */
    @Transactional
    public User register(NewCustomer customer) {
        // Check everything before writing anything.
        if (customer.password().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw invalid("password", "must be at most " + MAX_PASSWORD_BYTES + " bytes");
        }
        CardDetails card = customer.paymentMethod();
        String cardDigits = card == null ? null : cardDigits(card.cardNumber());
        YearMonth expiry = card == null ? null : expiry(card.expiry());

        String email = customer.email().trim().toLowerCase(Locale.ROOT);
        if (userDao.findByEmail(email).isPresent()) {
            throw emailTaken();
        }

        String firstName = customer.firstName().trim();
        String lastName = customer.lastName().trim();
        long userId;
        try {
            userId = userDao.insert(new User(null, email, passwordEncoder.encode(customer.password()),
                    firstName, lastName, blankToNull(customer.phone()), "CUSTOMER", null, null));
        } catch (DuplicateKeyException e) {
            // Someone registered the same email between the check above and this insert.
            throw emailTaken();
        }

        AddressDetails shipping = customer.shippingAddress();
        if (shipping != null) {
            String fullName = isBlank(shipping.fullName()) ? firstName + " " + lastName : shipping.fullName().trim();
            String country = isBlank(shipping.country()) ? "Canada" : shipping.country().trim();
            addressDao.insert(new Address(null, userId, "SHIPPING", fullName, shipping.street().trim(),
                    shipping.city().trim(), shipping.province().trim(), country, shipping.postalCode().trim(),
                    blankToNull(shipping.phone()), true, null));
        }

        if (card != null) {
            String last4 = cardDigits.substring(cardDigits.length() - 4);
            // Mock token standing in for one issued by the payment service.
            String token = "tok_" + UUID.randomUUID();
            paymentMethodDao.insert(new PaymentMethod(null, userId, card.cardHolder().trim(), cardBrand(cardDigits),
                    last4, expiry.getMonthValue(), expiry.getYear(), token, null, true, null));
        }

        return userDao.findById(userId)
                .orElseThrow(() -> new IllegalStateException("User " + userId + " vanished after insert"));
    }

    /** The card number without spaces, after checking it is 13 to 19 digits. */
    private static String cardDigits(String cardNumber) {
        String digits = cardNumber == null ? "" : cardNumber.replace(" ", "");
        if (!digits.matches("\\d{13,19}")) {
            throw invalid("paymentMethod.cardNumber", "must be 13 to 19 digits");
        }
        return digits;
    }

    /** Parses {@code MM/YY} and checks the card has not expired (it is valid to the end of that month). */
    private YearMonth expiry(String text) {
        if (text == null || !text.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw invalid("paymentMethod.expiry", "must be MM/YY");
        }
        YearMonth expiry = YearMonth.of(2000 + Integer.parseInt(text.substring(3)), Integer.parseInt(text.substring(0, 2)));
        if (expiry.isBefore(YearMonth.now(clock))) {
            throw invalid("paymentMethod.expiry", "must not be in the past");
        }
        return expiry;
    }

    /** The card network, from the number's leading digits. */
    static String cardBrand(String digits) {
        int first2 = Integer.parseInt(digits.substring(0, 2));
        int first4 = Integer.parseInt(digits.substring(0, 4));
        if (digits.startsWith("4")) {
            return "VISA";
        }
        if ((first2 >= 51 && first2 <= 55) || (first4 >= 2221 && first4 <= 2720)) {
            return "MASTERCARD";
        }
        if (first2 == 34 || first2 == 37) {
            return "AMEX";
        }
        if (digits.startsWith("6011") || first2 == 65) {
            return "DISCOVER";
        }
        return "OTHER";
    }

    private static ConflictException emailTaken() {
        return new ConflictException("EMAIL_TAKEN", "An account with this email already exists");
    }

    private static BadRequestException invalid(String field, String message) {
        return new BadRequestException(field + ": " + message, List.of(new FieldProblem(field, message)));
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String blankToNull(String s) {
        return isBlank(s) ? null : s.trim();
    }
}
