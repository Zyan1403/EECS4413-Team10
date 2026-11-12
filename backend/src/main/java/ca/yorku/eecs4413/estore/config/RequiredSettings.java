package ca.yorku.eecs4413.estore.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Stops startup with one clear message when a required setting is missing, instead of a
 * confusing database or login error later. Secrets have no defaults anywhere in the repo,
 * so each developer and each deployment must supply them (see .env.example).
 */
@Configuration
public class RequiredSettings {

    /** Spring property -> the environment variable that supplies it. */
    private static final Map<String, String> REQUIRED = new LinkedHashMap<>();
    static {
        REQUIRED.put("spring.datasource.url", "DATABASE_URL");
        REQUIRED.put("spring.datasource.username", "DB_USER");
        REQUIRED.put("spring.datasource.password", "DB_PASSWORD");
        REQUIRED.put("app.jwt.secret", "JWT_SECRET");
        REQUIRED.put("app.cors.allowed-origins", "CORS_ALLOWED_ORIGINS");
    }

    public RequiredSettings(Environment env) {
        List<String> missing = new ArrayList<>();
        REQUIRED.forEach((property, variable) -> {
            if (isBlank(env, property)) {
                missing.add(variable);
            }
        });
        if (!missing.isEmpty()) {
            String[] profiles = env.getActiveProfiles().length > 0 ? env.getActiveProfiles() : env.getDefaultProfiles();
            throw new IllegalStateException("Missing required setting(s): " + String.join(", ", missing)
                    + " (profile: " + Arrays.toString(profiles)
                    + "). Copy .env.example to .env and fill it in, or set them as environment variables.");
        }
    }

    private static boolean isBlank(Environment env, String property) {
        try {
            String value = env.getProperty(property);
            return value == null || value.isBlank();
        } catch (IllegalArgumentException unresolvedPlaceholder) {
            return true; // e.g. ${DB_PASSWORD} with no such variable
        }
    }
}
