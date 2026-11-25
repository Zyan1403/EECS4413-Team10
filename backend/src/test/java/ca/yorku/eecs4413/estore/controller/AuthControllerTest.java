package ca.yorku.eecs4413.estore.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.IdentityService;
import ca.yorku.eecs4413.estore.service.Session;
import ca.yorku.eecs4413.estore.service.TokenService;
import ca.yorku.eecs4413.estore.service.UnauthorizedException;

import jakarta.servlet.http.Cookie;

/**
 * Tests the /api/auth endpoints and the cookie security at the HTTP level (JSON, validation,
 * status codes, cookies), with the service mocked. Uses the real SecurityConfig and token signing.
 */
@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class AuthControllerTest {

    private static final User ADA = new User(7L, "ada@example.com", "$2a$10$secret-hash", "Ada", "Lovelace",
            null, "CUSTOMER", Instant.now(), Instant.now());

    private static final String VALID = """
            {
              "firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com",
              "password": "correct horse", "phone": "416-555-0100",
              "shippingAddress": { "street": "4700 Keele St", "city": "Toronto", "province": "ON", "postalCode": "M3J 1P3" },
              "paymentMethod": { "cardHolder": "Ada Lovelace", "cardNumber": "4242 4242 4242 4242", "expiry": "08/28" }
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IdentityService identityService;

    private ResultActions register(String json) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void validRequestReturns201AndTheUserWithoutPasswordHash() throws Exception {
        when(identityService.register(any())).thenReturn(ADA);

        register(VALID)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.firstName").value("Ada"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void addressAndCardAreOptional() throws Exception {
        when(identityService.register(any())).thenReturn(ADA);

        register("""
                { "firstName": "Ada", "lastName": "Lovelace", "email": "ada@example.com", "password": "correct horse" }
                """).andExpect(status().isCreated());
    }

    @Test
    void missingFieldsReturn400() throws Exception {
        register("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        verify(identityService, never()).register(any());
    }

    @Test
    void invalidEmailReturns400() throws Exception {
        register(VALID.replace("ada@example.com", "not-an-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("email: must be a well-formed email address"));
    }

    @Test
    void shortPasswordReturns400() throws Exception {
        register(VALID.replace("correct horse", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("password: size must be between 8 and 72"));
    }

    @Test
    void badCardNumberReturns400() throws Exception {
        register(VALID.replace("4242 4242 4242 4242", "4242"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("paymentMethod.cardNumber: must be 13 to 19 digits"));
    }

    @Test
    void badExpiryFormatReturns400() throws Exception {
        register(VALID.replace("08/28", "2028-08"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("paymentMethod.expiry: must be MM/YY"));
    }

    @Test
    void incompleteAddressReturns400() throws Exception {
        register(VALID.replace("\"city\": \"Toronto\", ", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value("shippingAddress.city: must not be blank"));
    }

    @Test
    void takenEmailReturns409EmailTaken() throws Exception {
        when(identityService.register(any()))
                .thenThrow(new ConflictException("EMAIL_TAKEN", "An account with this email already exists"));

        register(VALID)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("EMAIL_TAKEN"));
    }

    @Test
    void expiredCardFromServiceReturns400() throws Exception {
        when(identityService.register(any())).thenThrow(new BadRequestException(
                "paymentMethod.expiry: must not be in the past",
                List.of(new FieldProblem("paymentMethod.expiry", "must not be in the past"))));

        register(VALID)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.message").value("paymentMethod.expiry: must not be in the past"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        register("{ \"firstName\": ")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    // ---- login, logout, me ----

    @Autowired
    private TokenService tokenService;

    private ResultActions login(String json) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void loginReturnsUserAndSetsHttpOnlyStrictCookie() throws Exception {
        when(identityService.login("ada@example.com", "correct horse"))
                .thenReturn(new Session(ADA, "signed.jwt.token", Duration.ofHours(2)));

        login("{ \"email\": \"ada@example.com\", \"password\": \"correct horse\" }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(header().string("Set-Cookie", containsString("AUTH_TOKEN=signed.jwt.token")))
                .andExpect(header().string("Set-Cookie", containsString("HttpOnly")))
                .andExpect(header().string("Set-Cookie", containsString("SameSite=Strict")))
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=7200")));
    }

    @Test
    void wrongLoginReturns401InvalidCredentialsAndNoCookie() throws Exception {
        when(identityService.login(any(), any()))
                .thenThrow(new UnauthorizedException("INVALID_CREDENTIALS", "Incorrect email or password"));

        login("{ \"email\": \"ada@example.com\", \"password\": \"nope\" }")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.error.message").value("Incorrect email or password"))
                .andExpect(header().doesNotExist("Set-Cookie"));
    }

    @Test
    void loginWithMissingPasswordReturns400() throws Exception {
        login("{ \"email\": \"ada@example.com\" }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
        verify(identityService, never()).login(any(), any());
    }

    @Test
    void logoutReturns204AndExpiresTheCookieEvenWhenSignedOut() throws Exception {
        mvc.perform(post("/api/auth/logout"))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("AUTH_TOKEN=;")))
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void meWithoutCookieReturns401InStandardShape() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void meWithForgedCookieReturns401() throws Exception {
        mvc.perform(get("/api/auth/me").cookie(new Cookie("AUTH_TOKEN", "forged.token.value")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithValidCookieReturnsTheUser() throws Exception {
        when(identityService.currentUser(7L)).thenReturn(ADA);

        mvc.perform(get("/api/auth/me").cookie(new Cookie("AUTH_TOKEN", tokenService.issue(ADA))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.role").value("CUSTOMER"));
    }

    @Test
    void registerStillWorksWithAForgedCookie() throws Exception {
        when(identityService.register(any())).thenReturn(ADA);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID)
                        .cookie(new Cookie("AUTH_TOKEN", "forged.token.value")))
                .andExpect(status().isCreated());
    }

    @Test
    void routesNotListedAsPublicNeedSignIn() throws Exception {
        mvc.perform(get("/api/account"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void textWithANulCharacterIsABadRequest() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a\\u0000@x.com\",\"password\":\"password123\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.error.code").value("BAD_REQUEST"));
    }
}
