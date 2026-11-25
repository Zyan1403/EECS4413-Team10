package ca.yorku.eecs4413.estore.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ca.yorku.eecs4413.estore.config.JwtConfig;
import ca.yorku.eecs4413.estore.controller.security.SecurityConfig;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.service.CatalogService;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests the HTTP layer only (URLs, status codes, JSON), with the service mocked out. */
@WebMvcTest(ItemController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class ItemControllerTest {

    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            "Guitars", "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.png");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogService catalogService;

    @Test
    void listItemsReturnsJsonArray() throws Exception {
        when(catalogService.listItems()).thenReturn(List.of(GUITAR));

        mvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("GTR-001"))
                .andExpect(jsonPath("$[0].quantity").value(4));
    }

    @Test
    void getItemReturnsOneItem() throws Exception {
        when(catalogService.getItem(1L)).thenReturn(GUITAR);

        mvc.perform(get("/api/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Stratocaster"))
                .andExpect(jsonPath("$.brand").value("Fender"))
                .andExpect(jsonPath("$.price").value(1099.99))
                .andExpect(jsonPath("$.quantity").value(4));
    }

    @Test
    void unknownItemReturns404InStandardErrorShape() throws Exception {
        when(catalogService.getItem(99L)).thenThrow(new NotFoundException("Item 99 not found"));

        mvc.perform(get("/api/items/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"))
                .andExpect(jsonPath("$.error.message").value("Item 99 not found"));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mvc.perform(get("/api/items/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void catalogStillWorksWithAnExpiredOrForgedCookie() throws Exception {
        when(catalogService.listItems()).thenReturn(List.of(GUITAR));

        mvc.perform(get("/api/items").cookie(new Cookie("AUTH_TOKEN", "not-a-valid-token")))
                .andExpect(status().isOk());
    }
}
