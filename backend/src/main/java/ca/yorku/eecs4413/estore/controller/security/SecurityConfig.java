package ca.yorku.eecs4413.estore.controller.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.fasterxml.jackson.databind.ObjectMapper;

import ca.yorku.eecs4413.estore.controller.dto.ApiError;
import ca.yorku.eecs4413.estore.service.TokenService;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Which endpoints need a signed-in user, and which need an admin. Everything is locked unless
 * listed as public here, so a new endpoint is protected by default; add public ones (e.g.
 * GET /api/categories) to the permitAll lists.
 *
 * <ul>
 * <li>Public: health, register/login/logout, GET catalog, product images, pricing a guest cart,
 * creating an account at checkout.</li>
 * <li>Admin only: everything under {@code /api/admin} (signed out gets 401, a customer 403).</li>
 * <li>Everything else: any signed-in user (customer or admin).</li>
 * </ul>
 *
 * <p>This class is in the controller layer, not {@code config}, because it wires in
 * {@link TokenService} and only controllers may call services ({@code LayeredArchitectureTest}).
 *
 * <p>CSRF protection is off: the API is stateless JSON, and the login cookie is
 * SameSite=Strict, so browsers never send it on requests started by another site.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, TokenService tokenService,
            ObjectMapper objectMapper) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults()) // uses the origins from config/WebConfig
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .addFilterBefore(new AuthCookieFilter(tokenService), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/auth/me").authenticated()
                        .requestMatchers("/api/health", "/api/auth/**", "/images/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/items/**", "/api/categories").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/cart/guest", "/api/checkout/register").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((request, response, ex) -> writeError(response, objectMapper,
                                HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Sign in to continue"))
                        .accessDeniedHandler((request, response, ex) -> writeError(response, objectMapper,
                                HttpStatus.FORBIDDEN, "FORBIDDEN", "You don't have access to this")));
        return http.build();
    }

    /** Same JSON error shape as ApiExceptionHandler, for errors raised before a controller runs. */
    private static void writeError(HttpServletResponse response, ObjectMapper objectMapper, HttpStatus status,
            String code, String message) throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), ApiError.of(code, message));
    }
}
