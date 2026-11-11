package ca.yorku.eecs4413.estore;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the e-store backend.
 *
 * <p>The code is split into layers, one package each. A request flows top to bottom,
 * and each layer only calls the one directly below it:
 *
 * <pre>
 *   controller  REST endpoints: validate input, call a service, return JSON
 *       |
 *   service     business logic
 *       |
 *   dao         interfaces + JDBC implementations; the only place SQL lives
 *       |
 *   PostgreSQL
 * </pre>
 *
 * {@code model} holds the domain classes passed between layers, and {@code config}
 * holds Spring configuration. {@code LayeredArchitectureTest} fails the build if a
 * class breaks these rules.
 */
@SpringBootApplication
public class EstoreApplication {

	public static void main(String[] args) {
		SpringApplication.run(EstoreApplication.class, args);
	}
}
