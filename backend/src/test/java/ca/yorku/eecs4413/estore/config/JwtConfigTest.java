package ca.yorku.eecs4413.estore.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class JwtConfigTest {

    @Test
    void secretShorterThan32BytesStopsStartupWithAClearMessage() {
        assertThatThrownBy(() -> new JwtConfig("too-short"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET must be at least 32 bytes");
    }
}
