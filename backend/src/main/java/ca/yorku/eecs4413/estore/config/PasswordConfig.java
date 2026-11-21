package ca.yorku.eecs4413.estore.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * The one password hasher for the whole app. Services ask for a {@link PasswordEncoder} and
 * never know it is BCrypt, so the algorithm can change here alone.
 */
@Configuration
public class PasswordConfig {

    /** BCrypt with the default cost of 10, the same as the seeded demo accounts. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
