package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import ca.yorku.eecs4413.estore.dao.AddressDao;
import ca.yorku.eecs4413.estore.dao.PaymentMethodDao;
import ca.yorku.eecs4413.estore.dao.UserDao;
import ca.yorku.eecs4413.estore.model.Address;
import ca.yorku.eecs4413.estore.model.PaymentMethod;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.AccountUpdate.CardAction;

/** Profile view and update, with the DAOs mocked. "Today" is fixed at 21 Nov 2026. */
class AccountServiceTest {

    private static final Clock NOV_2026 = Clock.fixed(Instant.parse("2026-11-21T12:00:00Z"), ZoneOffset.UTC);
    private static final User SAM = new User(2L, "sam@example.com", "hash", "Sam", "Lee", "416-555-0101", "CUSTOMER", null, null);
    private static final Address SAM_SHIPPING = new Address(10L, 2L, "SHIPPING", "Sam Lee", "12 Maple Ave", "Toronto",
            "ON", "Canada", "M4B 1B3", null, true, null);
    private static final PaymentMethod SAM_CARD = new PaymentMethod(30L, 2L, "Sam Lee", "VISA", "4242", 8, 2029,
            "tok_demo", null, true, null);
    private static final AddressDetails NEW_HOME = new AddressDetails("", "4700 Keele St", "Toronto", "ON", "", "M3J 1P3", null);
    private static final CardDetails NEW_CARD = new CardDetails("Sam Lee", "5555 5555 5555 4444", "12/30", null);

    private UserDao userDao;
    private AddressDao addressDao;
    private PaymentMethodDao paymentMethodDao;
    private AccountService service;

    @BeforeEach
    void setUp() {
        userDao = mock(UserDao.class);
        addressDao = mock(AddressDao.class);
        paymentMethodDao = mock(PaymentMethodDao.class);
        service = new AccountService(userDao, addressDao, paymentMethodDao, NOV_2026);

        when(userDao.findById(2L)).thenReturn(Optional.of(SAM));
        when(userDao.updateProfile(eq(2L), anyString(), anyString(), any())).thenReturn(true);
        when(addressDao.findDefault(anyLong(), anyString())).thenReturn(Optional.empty());
        when(paymentMethodDao.findDefault(anyLong())).thenReturn(Optional.empty());
    }

    private static AccountUpdate update(AddressDetails shipping, AddressDetails billing, CardAction action, CardDetails card) {
        return new AccountUpdate(" Samuel ", "Lee", " ", shipping, billing, action, card);
    }

    @Test
    void getAccountReturnsUserAndDefaults() {
        when(addressDao.findDefault(2L, "SHIPPING")).thenReturn(Optional.of(SAM_SHIPPING));
        when(paymentMethodDao.findDefault(2L)).thenReturn(Optional.of(SAM_CARD));

        Account account = service.getAccount(2L);

        assertThat(account.user()).isEqualTo(SAM);
        assertThat(account.shippingAddress()).isEqualTo(SAM_SHIPPING);
        assertThat(account.billingAddress()).isNull();
        assertThat(account.paymentMethod()).isEqualTo(SAM_CARD);
    }

    @Test
    void getAccountForUnknownUserIsNotFound() {
        assertThatThrownBy(() -> service.getAccount(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void updateSavesTrimmedNameAndBlankPhoneAsNull() {
        service.updateAccount(2L, update(null, null, CardAction.KEEP, null));

        verify(userDao).updateProfile(2L, "Samuel", "Lee", null);
    }

    @Test
    void newAddressIsAddedAsDefaultWithOwnNameAndCanada() {
        service.updateAccount(2L, update(NEW_HOME, null, CardAction.KEEP, null));

        ArgumentCaptor<Address> saved = ArgumentCaptor.forClass(Address.class);
        verify(addressDao).insert(saved.capture());
        assertThat(saved.getValue().kind()).isEqualTo("SHIPPING");
        assertThat(saved.getValue().isDefault()).isTrue();
        assertThat(saved.getValue().fullName()).isEqualTo("Samuel Lee");
        assertThat(saved.getValue().country()).isEqualTo("Canada");
    }

    @Test
    void existingDefaultAddressIsOverwrittenInPlace() {
        when(addressDao.findDefault(2L, "SHIPPING")).thenReturn(Optional.of(SAM_SHIPPING));

        service.updateAccount(2L, update(NEW_HOME, null, CardAction.KEEP, null));

        ArgumentCaptor<Address> saved = ArgumentCaptor.forClass(Address.class);
        verify(addressDao).update(saved.capture());
        assertThat(saved.getValue().id()).isEqualTo(10L);
        assertThat(saved.getValue().street()).isEqualTo("4700 Keele St");
        verify(addressDao, never()).insert(any());
    }

    @Test
    void nullAddressDeletesTheSavedDefault() {
        when(addressDao.findDefault(2L, "SHIPPING")).thenReturn(Optional.of(SAM_SHIPPING));

        service.updateAccount(2L, update(null, null, CardAction.KEEP, null));

        verify(addressDao).delete(10L, 2L);
    }

    @Test
    void keepLeavesTheCardAlone() {
        when(paymentMethodDao.findDefault(2L)).thenReturn(Optional.of(SAM_CARD));

        service.updateAccount(2L, update(null, null, CardAction.KEEP, null));

        verify(paymentMethodDao, never()).delete(anyLong(), anyLong());
        verify(paymentMethodDao, never()).insert(any());
    }

    @Test
    void removeDeletesTheCard() {
        when(paymentMethodDao.findDefault(2L)).thenReturn(Optional.of(SAM_CARD));

        service.updateAccount(2L, update(null, null, CardAction.REMOVE, null));

        verify(paymentMethodDao).delete(30L, 2L);
        verify(paymentMethodDao, never()).insert(any());
    }

    @Test
    void replaceSwapsTheCardKeepingOnlySafeParts() {
        when(paymentMethodDao.findDefault(2L)).thenReturn(Optional.of(SAM_CARD));

        service.updateAccount(2L, update(null, null, CardAction.REPLACE, NEW_CARD));

        verify(paymentMethodDao).delete(30L, 2L);
        ArgumentCaptor<PaymentMethod> saved = ArgumentCaptor.forClass(PaymentMethod.class);
        verify(paymentMethodDao).insert(saved.capture());
        assertThat(saved.getValue().cardBrand()).isEqualTo("MASTERCARD");
        assertThat(saved.getValue().cardLast4()).isEqualTo("4444");
        assertThat(saved.getValue().expYear()).isEqualTo(2030);
        assertThat(saved.getValue().isDefault()).isTrue();
    }

    @Test
    void expiredReplacementCardChangesNothing() {
        CardDetails expired = new CardDetails("Sam Lee", "4242424242424242", "10/26", null);

        assertThatThrownBy(() -> service.updateAccount(2L, update(NEW_HOME, null, CardAction.REPLACE, expired)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("paymentMethod.expiry: must not be in the past");
        verify(userDao, never()).updateProfile(anyLong(), any(), any(), any());
        verify(addressDao, never()).insert(any());
    }

    @Test
    void updateForUnknownUserIsNotFound() {
        assertThatThrownBy(() -> service.updateAccount(99L, update(null, null, CardAction.KEEP, null)))
                .isInstanceOf(NotFoundException.class);
        verify(addressDao, never()).insert(any());
    }
}
