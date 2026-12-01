package ca.yorku.eecs4413.estore.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import ca.yorku.eecs4413.estore.model.Bestseller;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemFacets;
import ca.yorku.eecs4413.estore.service.BadRequestException;
import ca.yorku.eecs4413.estore.service.CatalogService;
import ca.yorku.eecs4413.estore.service.FieldProblem;
import ca.yorku.eecs4413.estore.service.NotFoundException;
import ca.yorku.eecs4413.estore.service.PageResult;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests the HTTP layer only (URLs, status codes, JSON), with the service mocked out. */
@WebMvcTest(ItemController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class ItemControllerTest {

    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            GUITARS, "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.jpg");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogService catalogService;

    // ---- GET /api/items ----

    @Test
    void listReturnsAPageOfItemSummaries() throws Exception {
        when(catalogService.searchItems(null, null, null, null, null, 0, 20))
                .thenReturn(new PageResult<>(List.of(GUITAR), 0, 20, 1));

        mvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].sku").value("GTR-001"))
                .andExpect(jsonPath("$.content[0].quantity").value(4))
                .andExpect(jsonPath("$.content[0].price").value(1099.99))
                .andExpect(jsonPath("$.content[0].category.id").value(1))
                .andExpect(jsonPath("$.content[0].category.slug").value("guitars"))
                .andExpect(jsonPath("$.content[0].category.name").value("Guitars"))
                .andExpect(jsonPath("$.content[0].description").doesNotExist());
    }

    @Test
    void filtersAndPagingArePassedToTheService() throws Exception {
        when(catalogService.searchItems("guitars", "Fender", "Player II", "strat", "price_desc", 1, 5))
                .thenReturn(new PageResult<>(List.of(), 1, 5, 0));

        mvc.perform(get("/api/items")
                        .param("category", "guitars").param("brand", "Fender").param("model", "Player II")
                        .param("q", "strat").param("sort", "price_desc").param("page", "1").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.page").value(1));
    }

    @Test
    void serviceRejectionIs400() throws Exception {
        when(catalogService.searchItems(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new BadRequestException("size: must be between 1 and 100",
                        List.of(new FieldProblem("size", "must be between 1 and 100"))));

        mvc.perform(get("/api/items").param("size", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void unknownSortIs400BadRequest() throws Exception {
        when(catalogService.searchItems(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenThrow(new BadRequestException("Unknown sort. Use price_asc, price_desc, name_asc or name_desc"));

        mvc.perform(get("/api/items").param("sort", "rating"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.error.message").value("Unknown sort. Use price_asc, price_desc, name_asc or name_desc"));
    }

    @Test
    void nonNumericPageIs400() throws Exception {
        mvc.perform(get("/api/items").param("page", "two"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
        verify(catalogService, never()).searchItems(any(), any(), any(), any(), any(), anyInt(), anyInt());
    }

    @Test
    void catalogStillWorksWithAnExpiredOrForgedCookie() throws Exception {
        when(catalogService.searchItems(null, null, null, null, null, 0, 20))
                .thenReturn(new PageResult<>(List.of(GUITAR), 0, 20, 1));

        mvc.perform(get("/api/items").cookie(new Cookie("AUTH_TOKEN", "not-a-valid-token")))
                .andExpect(status().isOk());
    }

    // ---- GET /api/items/facets ----

    @Test
    void facetsReturnBrandsAndModelsInTheContractShape() throws Exception {
        when(catalogService.facets("amps", "Fender"))
                .thenReturn(new ItemFacets(List.of("Fender", "Orange"), List.of("Blues Junior IV", "Rumble 40")));

        mvc.perform(get("/api/items/facets").param("category", "amps").param("brand", "Fender"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brands[0]").value("Fender"))
                .andExpect(jsonPath("$.brands[1]").value("Orange"))
                .andExpect(jsonPath("$.models[1]").value("Rumble 40"));
    }

    @Test
    void facetsWorkLoggedOutWithNoParameters() throws Exception {
        when(catalogService.facets(null, null)).thenReturn(new ItemFacets(List.of("Boss"), List.of("DS-1")));

        mvc.perform(get("/api/items/facets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.brands[0]").value("Boss"));
    }

    // ---- GET /api/items/{id} ----

    @Test
    void getItemReturnsOneItemWithDescriptionAndCategory() throws Exception {
        when(catalogService.getItem(1L)).thenReturn(GUITAR);

        mvc.perform(get("/api/items/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Stratocaster"))
                .andExpect(jsonPath("$.description").value("Solid-body electric guitar"))
                .andExpect(jsonPath("$.category.slug").value("guitars"))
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

    // ---- GET /api/items/bestsellers ----

    @Test
    void bestsellersReturnsSixByDefaultWithUnitsSold() throws Exception {
        when(catalogService.bestsellers(6)).thenReturn(List.of(new Bestseller(GUITAR, 3)));

        mvc.perform(get("/api/items/bestsellers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].sku").value("GTR-001"))
                .andExpect(jsonPath("$[0].quantity").value(4))
                .andExpect(jsonPath("$[0].category.slug").value("guitars"))
                .andExpect(jsonPath("$[0].unitsSold").value(3));
    }

    @Test
    void bestsellersUsesTheLimitAndWorksSignedOut() throws Exception {
        when(catalogService.bestsellers(3)).thenReturn(List.of());

        mvc.perform(get("/api/items/bestsellers").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void bestsellersWithABadLimitIs400() throws Exception {
        when(catalogService.bestsellers(50)).thenThrow(new BadRequestException("limit: must be between 1 and 12",
                List.of(new FieldProblem("limit", "must be between 1 and 12"))));

        mvc.perform(get("/api/items/bestsellers").param("limit", "50"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.error.details[0].field").value("limit"));
    }
}
