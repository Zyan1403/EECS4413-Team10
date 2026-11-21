package ca.yorku.eecs4413.estore.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.RegisterRequest;
import ca.yorku.eecs4413.estore.controller.dto.UserResponse;
import ca.yorku.eecs4413.estore.service.IdentityService;
import jakarta.validation.Valid;

/** Account creation and sign-in endpoints. Public: no login needed. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final IdentityService identityService;

    public AuthController(IdentityService identityService) {
        this.identityService = identityService;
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
}
