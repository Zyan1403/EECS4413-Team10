package ca.yorku.eecs4413.estore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.IdentityService;

/** Tests POST /api/auth/register at the HTTP level (JSON, validation, status codes), with the service mocked. */
@WebMvcTest(AuthController.class)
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
}
