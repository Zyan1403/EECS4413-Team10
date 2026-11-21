package ca.yorku.eecs4413.estore.controller.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.model.User;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/**
 * Checks who may call what (T23), using the real SecurityConfig and real signed tokens
 * against a small controller that exists only in this test, so the rules are tested before
 * the real admin endpoints (T37–T40) are written.
 */
@WebMvcTest(SecurityRulesTest.RoutesForTest.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class, SecurityRulesTest.RoutesForTest.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class SecurityRulesTest {

    /** One route per kind of access rule. */
    @RestController
    static class RoutesForTest {

        @GetMapping("/api/admin/orders")
        String adminOrders(@AuthenticationPrincipal SignedInUser me) {
            return "admin " + me.id();
        }

        @PostMapping("/api/admin/items")
        String adminAddItem() {
            return "added";
        }

        @GetMapping("/api/account")
        String account(@AuthenticationPrincipal SignedInUser me) {
            return "account " + me.id();
        }

        @PostMapping("/api/items")
        String postToCatalog() {
            return "should need sign-in";
        }
    }

    private static final User CUSTOMER = new User(2L, "sam@example.com", "hash", "Sam", "Lee", null, "CUSTOMER", null, null);
    private static final User ADMIN = new User(1L, "admin@example.com", "hash", "Store", "Admin", null, "ADMIN", null, null);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TokenService tokenService;

    private Cookie cookieFor(User user) {
        return new Cookie(AuthCookie.NAME, tokenService.issue(user));
    }

    // ---- admin routes ----

    @Test
    void adminRouteSignedOutIs401() throws Exception {
        mvc.perform(get("/api/admin/orders"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void adminRouteAsCustomerIs403() throws Exception {
        mvc.perform(get("/api/admin/orders").cookie(cookieFor(CUSTOMER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void adminWriteAsCustomerIs403() throws Exception {
        mvc.perform(post("/api/admin/items").cookie(cookieFor(CUSTOMER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminRouteAsAdminIsAllowed() throws Exception {
        mvc.perform(get("/api/admin/orders").cookie(cookieFor(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string("admin 1"));
        mvc.perform(post("/api/admin/items").cookie(cookieFor(ADMIN)))
                .andExpect(status().isOk());
    }

    @Test
    void adminRouteWithForgedCookieIs401() throws Exception {
        mvc.perform(get("/api/admin/orders").cookie(new Cookie(AuthCookie.NAME, "forged.admin.token")))
                .andExpect(status().isUnauthorized());
    }

    // ---- signed-in (customer) routes ----

    @Test
    void customerRouteSignedOutIs401() throws Exception {
        mvc.perform(get("/api/account"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerRouteWorksForCustomersAndAdmins() throws Exception {
        mvc.perform(get("/api/account").cookie(cookieFor(CUSTOMER)))
                .andExpect(status().isOk())
                .andExpect(content().string("account 2"));
        mvc.perform(get("/api/account").cookie(cookieFor(ADMIN)))
                .andExpect(status().isOk());
    }

    // ---- the public catalog is read-only ----

    @Test
    void onlyGetIsPublicOnTheCatalog() throws Exception {
        mvc.perform(post("/api/items"))
                .andExpect(status().isUnauthorized());
    }
}
