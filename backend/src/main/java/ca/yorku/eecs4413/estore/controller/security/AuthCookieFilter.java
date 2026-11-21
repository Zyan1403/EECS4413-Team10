package ca.yorku.eecs4413.estore.controller.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import ca.yorku.eecs4413.estore.service.TokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Runs once per request: if the {@code AUTH_TOKEN} cookie holds a valid token, marks the
 * request as coming from that user (with authority {@code ROLE_CUSTOMER} or
 * {@code ROLE_ADMIN}). A missing, expired or tampered cookie is ignored, so the request
 * simply counts as signed out; public endpoints keep working and protected ones return 401.
 */
public class AuthCookieFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    public AuthCookieFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Cookie cookie = WebUtils.getCookie(request, AuthCookie.NAME);
        if (cookie != null && !cookie.getValue().isBlank()) {
            tokenService.verify(cookie.getValue()).ifPresent(user -> {
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role()));
                var authentication = new UsernamePasswordAuthenticationToken(user, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            });
        }
        chain.doFilter(request, response);
    }
}
