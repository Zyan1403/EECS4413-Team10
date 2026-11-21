package ca.yorku.eecs4413.estore.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.model.User;

/**
 * Issues and checks login tokens: signed JWTs holding the user's id (as the subject), email
 * and role. Tokens are stateless, so signing out only deletes the cookie; a copied token
 * stays valid until it expires.
 */
@Service
public class TokenService {

    private static final String ISSUER = "estore";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final Duration validFor;
    private final Clock clock;

    @Autowired
    public TokenService(JwtEncoder encoder, JwtDecoder decoder, @Value("${app.jwt.ttl}") Duration validFor) {
        this(encoder, decoder, validFor, Clock.systemUTC());
    }

    /** Lets tests issue tokens "in the past", to check that expired ones are refused. */
    TokenService(JwtEncoder encoder, JwtDecoder decoder, Duration validFor, Clock clock) {
        this.encoder = encoder;
        this.decoder = decoder;
        this.validFor = validFor;
        this.clock = clock;
    }

    /** How long a new token is accepted. */
    public Duration validFor() {
        return validFor;
    }

    /** A signed token for this saved user. */
    public String issue(User user) {
        Instant now = clock.instant();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(String.valueOf(user.id()))
                .claim("email", user.email())
                .claim("role", user.role())
                .issuedAt(now)
                .expiresAt(now.plus(validFor))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * The user a token belongs to, or empty if the token is malformed, tampered with,
     * expired or not one of ours. Never throws, so a bad cookie just means "signed out".
     */
    public Optional<SignedInUser> verify(String token) {
        try {
            Jwt jwt = decoder.decode(token);
            if (!ISSUER.equals(jwt.getClaimAsString("iss"))) {
                return Optional.empty();
            }
            return Optional.of(new SignedInUser(Long.parseLong(jwt.getSubject()),
                    jwt.getClaimAsString("email"), jwt.getClaimAsString("role")));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
