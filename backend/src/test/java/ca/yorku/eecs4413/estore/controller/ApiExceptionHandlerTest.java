package ca.yorku.eecs4413.estore.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.ConflictException;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.ForbiddenException;
import ca.yorku.eecs4413.estore.service.PaymentDeniedException;
import ca.yorku.eecs4413.estore.service.PaymentUnavailableException;
import ca.yorku.eecs4413.estore.service.UnauthorizedException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Every error the API contract lists must come back as {"error":{"code","message"[,"details"]}}. */
class ApiExceptionHandlerTest {

    record Signup(@NotBlank String name, @Email @NotBlank String email) {
    }

    /** A throwaway controller whose endpoints each raise one kind of error. */
    @RestController
    static class Probe {
        @PostMapping("/probe/signup")
        String signup(@Valid @RequestBody Signup body) {
            return "ok";
        }

        @GetMapping("/probe/number/{n}")
        String number(@PathVariable int n) {
            return "ok";
        }

        @GetMapping("/probe/bad")
        String bad() {
            throw new BadRequestException("Quantity must be positive");
        }

        @GetMapping("/probe/bad-fields")
        String badFields() {
            throw new BadRequestException("Check the form", java.util.List.of(new FieldProblem("qty", "must be > 0")));
        }

        @GetMapping("/probe/unauth")
        String unauth() {
            throw new UnauthorizedException("Please sign in");
        }

        @GetMapping("/probe/login")
        String login() {
            throw new UnauthorizedException("INVALID_CREDENTIALS", "Wrong email or password");
        }

        @GetMapping("/probe/pay")
        String pay() {
            throw new PaymentDeniedException();
        }

        @GetMapping("/probe/pay-down")
        String payDown() {
            throw new PaymentUnavailableException();
        }

        @GetMapping("/probe/upload")
        String upload() {
            throw new org.springframework.web.multipart.MultipartException("no boundary");
        }

        @GetMapping("/probe/spring-4xx")
        String spring4xx() {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.GONE, "internal reason");
        }

        @GetMapping("/probe/forbidden")
        String forbidden() {
            throw new ForbiddenException("Admins only");
        }

        @GetMapping("/probe/conflict")
        String conflict() {
            throw new ConflictException("OUT_OF_STOCK", "Only 2 left");
        }

        @GetMapping("/probe/boom")
        String boom() {
            throw new IllegalStateException("secret internals");
        }
    }

    MockMvc mvc;

    /** No Spring context or security needed: just the probe controller plus the real handler. */
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(new Probe()).setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @Test
    void invalidBodyListsEveryBadField() throws Exception {
        mvc.perform(post("/probe/signup").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"email\":\"nope\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.message").exists())
                .andExpect(jsonPath("$.error.details.length()").value(2));
    }

    @Test
    void malformedJsonIsBadRequest() throws Exception {
        mvc.perform(post("/probe/signup").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("Malformed JSON request body"));
    }

    @Test
    void wrongTypeIsBadRequest() throws Exception {
        mvc.perform(get("/probe/number/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void wrongMethodIs405WithTheSharedBody() throws Exception {
        mvc.perform(get("/probe/signup"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void badRequestWithoutDetailsOmitsDetails() throws Exception {
        mvc.perform(get("/probe/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.details").doesNotExist());
    }

    @Test
    void badRequestWithFieldsIsValidationFailed() throws Exception {
        mvc.perform(get("/probe/bad-fields"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("qty"));
    }

    @Test
    void unauthorizedIs401() throws Exception {
        mvc.perform(get("/probe/unauth")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        mvc.perform(get("/probe/login")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void paymentDeniedIs402WithTheContractMessage() throws Exception {
        mvc.perform(get("/probe/pay"))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_DENIED"))
                .andExpect(jsonPath("$.error.message").value("Credit Card Authorization Failed."));
    }

    @Test
    void paymentServiceDownIs503() throws Exception {
        mvc.perform(get("/probe/pay-down")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error.code").value("PAYMENT_UNAVAILABLE"));
    }

    @Test
    void brokenUploadIsBadRequest() throws Exception {
        mvc.perform(get("/probe/upload")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void otherSpringRequestErrorsKeepTheirStatus() throws Exception {
        mvc.perform(get("/probe/spring-4xx")).andExpect(status().isGone())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("The request could not be processed"));
    }

    @Test
    void forbiddenIs403() throws Exception {
        mvc.perform(get("/probe/forbidden")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void conflictUsesItsOwnCode() throws Exception {
        mvc.perform(get("/probe/conflict")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("OUT_OF_STOCK"));
    }

    @Test
    void unexpectedErrorsDoNotLeakDetails() throws Exception {
        mvc.perform(get("/probe/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.error.message").value("Something went wrong"));
    }
}
