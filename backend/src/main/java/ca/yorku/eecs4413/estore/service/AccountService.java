package ca.yorku.eecs4413.estore.service;

import java.time.Clock;
import java.time.YearMonth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.User;

/**
 * Profile component: viewing and updating a customer's details, default addresses and default
 * card (C06, C07). Takes the user id as a parameter, so the admin pages (T38) can reuse it.
 */
@Service
public class AccountService {

    private final UserDao userDao;
    private final AddressDao addressDao;
    private final PaymentMethodDao paymentMethodDao;
    private final Clock clock;

    @Autowired
    public AccountService(UserDao userDao, AddressDao addressDao, PaymentMethodDao paymentMethodDao) {
        this(userDao, addressDao, paymentMethodDao, Clock.systemDefaultZone());
    }

    /** Lets tests fix "today", for the card expiry check. */
    AccountService(UserDao userDao, AddressDao addressDao, PaymentMethodDao paymentMethodDao, Clock clock) {
        this.userDao = userDao;
        this.addressDao = addressDao;
        this.paymentMethodDao = paymentMethodDao;
        this.clock = clock;
    }

    /**
     * The user's details and saved defaults.
     *
     * @throws NotFoundException if there is no such user
     */
    public Account getAccount(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("Account " + userId + " not found"));
        return new Account(user,
                addressDao.findDefault(userId, "SHIPPING").orElse(null),
                addressDao.findDefault(userId, "BILLING").orElse(null),
                paymentMethodDao.findDefault(userId).orElse(null));
    }

    /**
     * Saves new details in one transaction: if any part fails, nothing changes. Past orders
     * are not affected, because each order keeps its own copy of the address and card.
     *
     * @return the account as saved
     * @throws NotFoundException   if there is no such user
     * @throws BadRequestException if the new card is invalid or expired
     */
    @Transactional
    public Account updateAccount(long userId, AccountUpdate update) {
        // Check the card before writing anything.
        CardRules.CheckedCard newCard = update.cardAction() == AccountUpdate.CardAction.REPLACE
                ? CardRules.check(update.card(), YearMonth.now(clock))
                : null;

        String firstName = update.firstName().trim();
        String lastName = update.lastName().trim();
        if (!userDao.updateProfile(userId, firstName, lastName, AddressRules.blankToNull(update.phone()))) {
            throw new NotFoundException("Account " + userId + " not found");
        }

        String ownName = firstName + " " + lastName;
        saveDefaultAddress(userId, "SHIPPING", update.shippingAddress(), ownName);
        saveDefaultAddress(userId, "BILLING", update.billingAddress(), ownName);

        switch (update.cardAction()) {
            case KEEP -> { }
            case REMOVE -> deleteDefaultCard(userId);
            case REPLACE -> {
                deleteDefaultCard(userId);
                paymentMethodDao.insert(newCard.toPaymentMethod(userId));
            }
        }
        return getAccount(userId);
    }

    /** Overwrites the default address of this kind, adds one if there is none, or deletes it if {@code details} is null. */
    private void saveDefaultAddress(long userId, String kind, AddressDetails details, String ownName) {
        Address current = addressDao.findDefault(userId, kind).orElse(null);
        if (details == null) {
            if (current != null) {
                addressDao.delete(current.id(), userId);
            }
        } else if (current == null) {
            addressDao.insert(AddressRules.toDefaultAddress(null, userId, kind, details, ownName));
        } else {
            addressDao.update(AddressRules.toDefaultAddress(current.id(), userId, kind, details, ownName));
        }
    }

    private void deleteDefaultCard(long userId) {
        paymentMethodDao.findDefault(userId).ifPresent(card -> paymentMethodDao.delete(card.id(), userId));
    }
}
