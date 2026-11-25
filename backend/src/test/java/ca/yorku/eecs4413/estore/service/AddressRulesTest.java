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
    void cuttingCountsCharactersTheWayTheDatabaseDoes() {
        String emoji = "🎸"; // one character, two Java chars

        String saved = AddressRules.toDefaultAddress(null, 1L, "SHIPPING", NO_NAME, emoji.repeat(201)).fullName();

        assertThat(saved).isEqualTo(emoji.repeat(200));
    }
}
