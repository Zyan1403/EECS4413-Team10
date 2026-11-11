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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.service.CatalogService;
import ca.yorku.eecs4413.estore.service.NotFoundException;

/** Tests the HTTP layer only (URLs, status codes, JSON), with the service mocked out. */
@WebMvcTest(ItemController.class)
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
                .andExpect(jsonPath("$.name").value("Stratocaster"));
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
}
