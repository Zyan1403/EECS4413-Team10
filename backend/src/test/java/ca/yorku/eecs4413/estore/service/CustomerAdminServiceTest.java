package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.User;

/** Admin customer accounts, with the user DAO and the reused services mocked. */
class CustomerAdminServiceTest {

    private static final User SAM = new User(2L, "sam@example.com", "hash", "Sam", "Lee", "416-555-0101",
            "CUSTOMER", null, null);
    private static final User ADMIN = new User(1L, "admin@example.com", "hash", "Store", "Admin", null,
            "ADMIN", null, null);
    private static final Account ACCOUNT = new Account(SAM, null, null, null);

    private UserDao userDao;
    private AccountService accountService;
    private OrderService orderService;
    private CustomerAdminService service;

    @BeforeEach
    void setUp() {
        userDao = mock(UserDao.class);
        accountService = mock(AccountService.class);
        orderService = mock(OrderService.class);
        service = new CustomerAdminService(userDao, accountService, orderService);
    }

    // ---- search ----

    @Test
    void searchPagesWithOffsetAndTrimsQuery() {
        when(userDao.search("sam", 10, 20)).thenReturn(List.of(SAM));
        when(userDao.count("sam")).thenReturn(21L);

        PageResult<User> page = service.searchCustomers("  sam ", 2, 10);

        assertThat(page.content()).containsExactly(SAM);
        assertThat(page.totalElements()).isEqualTo(21);
        assertThat(page.totalPages()).isEqualTo(3);
    }

    @Test
    void blankSearchListsEveryone() {
        when(userDao.search(null, 20, 0)).thenReturn(List.of(SAM));
        when(userDao.count(null)).thenReturn(1L);

        assertThat(service.searchCustomers("   ", 0, 20).content()).containsExactly(SAM);
    }

    @Test
    void noSearchTextListsEveryone() {
        when(userDao.search(null, 20, 0)).thenReturn(List.of(SAM));
        when(userDao.count(null)).thenReturn(1L);

        assertThat(service.searchCustomers(null, 0, 20).content()).containsExactly(SAM);
    }

    @Test
    void badSearchParametersAreRejected() {
        assertThatThrownBy(() -> service.searchCustomers(null, -1, 20))
                .isInstanceOf(BadRequestException.class).hasMessage("page: must be 0 or more");
        assertThatThrownBy(() -> service.searchCustomers(null, 0, 101))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.searchCustomers("x".repeat(101), 0, 20))
                .isInstanceOf(BadRequestException.class).hasMessage("q: must be at most 100 characters");
        verify(userDao, never()).search(any(), anyInt(), anyInt());
    }

    // ---- details ----

    @Test
    void getCustomerReturnsTheirAccount() {
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(accountService.getAccount(2L)).thenReturn(ACCOUNT);

        assertThat(service.getCustomer(2L)).isEqualTo(ACCOUNT);
    }

    @Test
    void unknownCustomerIs404() {
        when(userDao.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getCustomer(99L))
                .isInstanceOf(NotFoundException.class).hasMessage("Customer 99 not found");
        verify(accountService, never()).getAccount(anyLong());
    }

    // ---- update ----

    @Test
    void updateTrimsNamesAndDropsBlankPhone() {
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(userDao.updateProfile(2L, "Samantha", "Lee", null)).thenReturn(true);
        when(accountService.getAccount(2L)).thenReturn(ACCOUNT);

        assertThat(service.updateCustomer(2L, " Samantha ", "Lee ", "  ")).isEqualTo(ACCOUNT);
        verify(userDao).updateProfile(2L, "Samantha", "Lee", null);
    }

    @Test
    void updateKeepsTrimmedPhone() {
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(userDao.updateProfile(2L, "Sam", "Lee", "416-555-0199")).thenReturn(true);
        when(accountService.getAccount(2L)).thenReturn(ACCOUNT);

        service.updateCustomer(2L, "Sam", "Lee", " 416-555-0199 ");

        verify(userDao).updateProfile(2L, "Sam", "Lee", "416-555-0199");
    }

    @Test
    void updatingUnknownCustomerIs404() {
        when(userDao.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateCustomer(99L, "A", "B", null))
                .isInstanceOf(NotFoundException.class).hasMessage("Customer 99 not found");
        verify(userDao, never()).updateProfile(anyLong(), any(), any(), any());
        verify(accountService, never()).getAccount(anyLong());
    }

    @Test
    void customerDeletedBetweenCheckAndUpdateIs404() {
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(userDao.updateProfile(anyLong(), any(), any(), any())).thenReturn(false);

        assertThatThrownBy(() -> service.updateCustomer(2L, "A", "B", null))
                .isInstanceOf(NotFoundException.class).hasMessage("Customer 2 not found");
    }

    // ---- admin accounts are not customers ----

    @Test
    void adminIdIs404ForDetailsUpdateAndHistory() {
        when(userDao.findById(1L)).thenReturn(Optional.of(ADMIN));

        assertThatThrownBy(() -> service.getCustomer(1L))
                .isInstanceOf(NotFoundException.class).hasMessage("Customer 1 not found");
        assertThatThrownBy(() -> service.updateCustomer(1L, "Hacked", "Name", null))
                .isInstanceOf(NotFoundException.class).hasMessage("Customer 1 not found");
        assertThatThrownBy(() -> service.purchaseHistory(1L, 0, 20))
                .isInstanceOf(NotFoundException.class);
        verify(userDao, never()).updateProfile(anyLong(), any(), any(), any());
        verify(accountService, never()).getAccount(anyLong());
        verify(orderService, never()).purchaseHistory(anyLong(), anyInt(), anyInt());
    }

    // ---- purchase history ----

    @Test
    void purchaseHistoryReusesOrderService() {
        PageResult<OrderDetails> history = new PageResult<>(List.of(), 1, 5, 0);
        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(orderService.purchaseHistory(2L, 1, 5)).thenReturn(history);

        assertThat(service.purchaseHistory(2L, 1, 5)).isSameAs(history);
    }

    @Test
    void purchaseHistoryOfUnknownCustomerIs404() {
        when(userDao.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.purchaseHistory(99L, 0, 20)).isInstanceOf(NotFoundException.class);
        verify(orderService, never()).purchaseHistory(anyLong(), anyInt(), anyInt());
    }
}
