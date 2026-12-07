package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.model.User;

/** Login tokens: a real signer and checker with a test secret, no Spring context. */
class TokenServiceTest {

    private static final String SECRET = "test-secret-for-unit-tests-only-0123456789";
    private static final User ADA = new User(7L, "ada@example.com", "hash", "Ada", "Lovelace", null, "CUSTOMER", null, null);

    private final JwtConfig jwt = new JwtConfig(SECRET);
    private final TokenService tokens = new TokenService(jwt.jwtEncoder(), jwt.jwtDecoder(), Duration.ofHours(2));

    @Test
    void issuedTokenVerifiesToTheSameUser() {
        String token = tokens.issue(ADA);

        assertThat(tokens.verify(token)).contains(new SignedInUser(7L, "ada@example.com", "CUSTOMER"));
    }

    @Test
    void tamperedTokenIsRefused() {
        String token = tokens.issue(ADA);
        String[] parts = token.split("\\.");
        // Swap in a payload claiming to be someone else, keeping the original signature.
        String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                "{\"iss\":\"estore\",\"sub\":\"1\",\"role\":\"ADMIN\",\"exp\":4102444800}".getBytes());
        String forged = parts[0] + "." + forgedPayload + "." + parts[2];

        assertThat(tokens.verify(forged)).isEmpty();
    }

    @Test
    void expiredTokenIsRefused() {
        Clock threeHoursAgo = Clock.fixed(Instant.now().minus(Duration.ofHours(3)), ZoneOffset.UTC);
        TokenService past = new TokenService(jwt.jwtEncoder(), jwt.jwtDecoder(), Duration.ofHours(2), threeHoursAgo);

        assertThat(tokens.verify(past.issue(ADA))).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRefused() {
        JwtConfig other = new JwtConfig("a-completely-different-secret-0123456789");
        String token = new TokenService(other.jwtEncoder(), other.jwtDecoder(), Duration.ofHours(2)).issue(ADA);

        assertThat(tokens.verify(token)).isEmpty();
    }

    @Test
    void garbageIsRefusedWithoutThrowing() {
        assertThat(tokens.verify("not-a-jwt")).isEmpty();
        assertThat(tokens.verify("")).isEmpty();
    }

    @Test
    void correctlySignedTokenFromAnotherIssuerIsRefused() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("some-other-app")
                .subject("1")
                .claim("email", "admin@example.com")
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofHours(1)))
                .build();
        String token = jwt.jwtEncoder().encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertThat(tokens.verify(token)).isEmpty();
    }

    @Test
    void tokenWhoseSubjectIsNotAUserIdIsRefusedWithoutThrowing() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("estore")
                .subject("not-a-number")
                .claim("role", "ADMIN")
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofHours(1)))
                .build();
        String token = jwt.jwtEncoder().encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        assertThat(tokens.verify(token)).isEmpty();
    }

    @Test
    void validForIsTheConfiguredLifetime() {
        assertThat(tokens.validFor()).isEqualTo(Duration.ofHours(2));
    }
}
