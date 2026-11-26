package ca.yorku.eecs4413.estore.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.User;

/**
 * Admin customer accounts (A06–A08, T38): finding customers, viewing one with their purchase
 * history, and correcting their name and phone. Reuses {@link AccountService} and
 * {@link OrderService}, which already take the user id as a parameter.
 */
@Service
public class CustomerAdminService {

    /** Longest search text accepted, so a huge query can't make a huge SQL statement. */
    static final int MAX_QUERY_LENGTH = 100;

    private final UserDao userDao;
    private final AccountService accountService;
    private final OrderService orderService;

    public CustomerAdminService(UserDao userDao, AccountService accountService, OrderService orderService) {
        this.userDao = userDao;
        this.accountService = accountService;
        this.orderService = orderService;
    }

    /**
     * One page of customers (admins are left out) whose name or email contains {@code query}
     * (ignoring case), ordered by id. A null or blank query lists every customer.
     *
     * @throws BadRequestException if the query is too long or the paging parameters are out of range
     */
    public PageResult<User> searchCustomers(String query, int page, int size) {
        int offset = PageResult.checkParameters(page, size);
        String q = query == null || query.isBlank() ? null : query.trim();
        if (q != null && q.length() > MAX_QUERY_LENGTH) {
            throw new BadRequestException("q: must be at most " + MAX_QUERY_LENGTH + " characters",
                    List.of(new FieldProblem("q", "must be at most " + MAX_QUERY_LENGTH + " characters")));
        }
        return new PageResult<>(userDao.search(q, size, offset), page, size, userDao.count(q));
    }

    /**
     * One customer's details and saved defaults.
     *
     * @throws NotFoundException if there is no such user, or it is an admin
     */
    public Account getCustomer(long customerId) {
        requireCustomer(customerId);
        return accountService.getAccount(customerId);
    }

    /**
     * Changes a customer's name and phone. Names are trimmed; a blank phone is removed.
     *
     * @return the account as saved
     * @throws NotFoundException if there is no such user, or it is an admin
     */
    @Transactional
    public Account updateCustomer(long customerId, String firstName, String lastName, String phone) {
        requireCustomer(customerId);
        if (!userDao.updateProfile(customerId, firstName.trim(), lastName.trim(), AddressRules.blankToNull(phone))) {
            throw notFound(customerId);
        }
        return accountService.getAccount(customerId);
    }

    /**
     * One page of a customer's orders, newest first, each with its lines.
     *
     * @throws NotFoundException   if there is no such user, or it is an admin
     * @throws BadRequestException if the paging parameters are out of range
     */
    public PageResult<OrderDetails> purchaseHistory(long customerId, int page, int size) {
        requireCustomer(customerId);
        return orderService.purchaseHistory(customerId, page, size);
    }

    /**
     * Admin accounts get the same 404 as missing ones: these pages manage customers only, and an
     * admin must not be able to edit another admin through them.
     */
    private void requireCustomer(long customerId) {
        if (userDao.findById(customerId).filter(u -> "CUSTOMER".equals(u.role())).isEmpty()) {
            throw notFound(customerId);
        }
    }

    private static NotFoundException notFound(long customerId) {
        return new NotFoundException("Customer " + customerId + " not found");
    }
}
