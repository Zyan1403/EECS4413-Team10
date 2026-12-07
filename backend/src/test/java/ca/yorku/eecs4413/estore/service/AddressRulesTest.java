package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class AddressRulesTest {

    private static final AddressDetails NO_NAME = new AddressDetails(null, "1 Main St", "Toronto", "ON", null,
            "M1M 1M1", null);

    @Test
    void aDefaultNameTooLongForTheColumnIsCut() {
        String longest = "a".repeat(100) + " " + "b".repeat(100);

        String saved = AddressRules.toDefaultAddress(null, 1L, "SHIPPING", NO_NAME, longest).fullName();

        assertThat(saved).hasSize(200).isEqualTo(longest.substring(0, 200));
    }

    @Test
    void textIsTrimmedAndBlankCountryAndPhoneGetDefaults() {
        AddressDetails typed = new AddressDetails("  Sam Lee ", " 12 Maple Ave ", " Toronto ", " ON ", "  ",
                " M4B 1B3 ", "   ");

        var saved = AddressRules.toDefaultAddress(7L, 2L, "BILLING", typed, "Ignored Name");

        assertThat(saved.id()).isEqualTo(7L);
        assertThat(saved.userId()).isEqualTo(2L);
        assertThat(saved.kind()).isEqualTo("BILLING");
        assertThat(saved.fullName()).isEqualTo("Sam Lee");
        assertThat(saved.street()).isEqualTo("12 Maple Ave");
        assertThat(saved.city()).isEqualTo("Toronto");
        assertThat(saved.province()).isEqualTo("ON");
        assertThat(saved.country()).isEqualTo("Canada");
        assertThat(saved.postalCode()).isEqualTo("M4B 1B3");
        assertThat(saved.phone()).isNull();
        assertThat(saved.isDefault()).isTrue();
    }

    @Test
    void givenCountryIsKeptAndNoNameUsesTheCustomersOwn() {
        AddressDetails typed = new AddressDetails(null, "1 Main St", "Buffalo", "NY", " USA ", "14201", "716-555-0100");

        var saved = AddressRules.toDefaultAddress(null, 2L, "SHIPPING", typed, "Sam Lee");

        assertThat(saved.country()).isEqualTo("USA");
        assertThat(saved.fullName()).isEqualTo("Sam Lee");
        assertThat(saved.phone()).isEqualTo("716-555-0100");
    }

    @Test
    void cuttingCountsCharactersTheWayTheDatabaseDoes() {
        String emoji = "🎸"; // one character, two Java chars

        String saved = AddressRules.toDefaultAddress(null, 1L, "SHIPPING", NO_NAME, emoji.repeat(201)).fullName();

        assertThat(saved).isEqualTo(emoji.repeat(200));
    }
}
