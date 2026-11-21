package ca.yorku.eecs4413.estore.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.LoginRequest;
import ca.yorku.eecs4413.estore.controller.dto.RegisterRequest;
import ca.yorku.eecs4413.estore.controller.dto.UserResponse;
import ca.yorku.eecs4413.estore.controller.security.AuthCookie;
import ca.yorku.eecs4413.estore.service.IdentityService;
import ca.yorku.eecs4413.estore.service.Session;
import ca.yorku.eecs4413.estore.service.SignedInUser;
import jakarta.validation.Valid;

/** Register, sign in, sign out and "who am I" (C01–C05). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IdentityService identityService;
    private final boolean secureCookie;

    public AuthController(IdentityService identityService, @Value("${app.auth.cookie-secure}") boolean secureCookie) {
        this.identityService = identityService;
        this.secureCookie = secureCookie;
    }

    /**
     * {@code POST /api/auth/register}: creates a customer account, optionally with a default
     * shipping address and card (C01–C03). Returns 201 and the new user. Does not sign in.
     */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(identityService.register(request.toNewCustomer()));
    }

    /**
     * {@code POST /api/auth/login}: checks the email and password (C04). Returns the user and
     * sets the {@code AUTH_TOKEN} cookie, or 401 INVALID_CREDENTIALS without saying which was wrong.
     */
    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(@Valid @RequestBody LoginRequest request) {
        Session session = identityService.login(request.email(), request.password());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE,
                        AuthCookie.create(session.token(), session.validFor(), secureCookie).toString())
                .body(UserResponse.from(session.user()));
    }

    /**
     * {@code POST /api/auth/logout}: deletes the cookie (C05). Always 204, even when already
     * signed out, so an expired session can still sign out cleanly.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, AuthCookie.clear(secureCookie).toString())
                .build();
    }

    /** {@code GET /api/auth/me}: the signed-in user. 401 if not signed in (checked by SecurityConfig). */
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal SignedInUser me) {
        return UserResponse.from(identityService.currentUser(me.id()));
    }
}
