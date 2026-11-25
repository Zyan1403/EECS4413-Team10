package ca.yorku.eecs4413.estore.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.service.CategoryService;
import ca.yorku.eecs4413.estore.service.CategorySummary;
import ca.yorku.eecs4413.estore.service.TokenService;

import jakarta.servlet.http.Cookie;

/** Tests GET /api/categories at the HTTP level, with the service mocked. */
@WebMvcTest(CategoryController.class)
@Import({ SecurityConfig.class, JwtConfig.class, TokenService.class })
@TestPropertySource(properties = { "app.jwt.secret=test-secret-for-unit-tests-only-0123456789",
        "app.jwt.ttl=2h", "app.auth.cookie-secure=false" })
class CategoryControllerTest {

    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Category UKULELES = new Category(10L, 1L, "Ukuleles", "ukuleles", 1);
    private static final Category DRUMS = new Category(4L, null, "Drums", "drums", 4);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void listsSectionsWithCountsAndSubcategoriesWithoutSigningIn() throws Exception {
        when(categoryService.listCategories()).thenReturn(List.of(
                new CategorySummary(GUITARS, 8, List.of(new CategorySummary(UKULELES, 2, List.of()))),
                new CategorySummary(DRUMS, 0, List.of())));

        mvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].slug").value("guitars"))
                .andExpect(jsonPath("$[0].name").value("Guitars"))
                .andExpect(jsonPath("$[0].itemCount").value(8))
                .andExpect(jsonPath("$[0].subcategories[0].slug").value("ukuleles"))
                .andExpect(jsonPath("$[0].subcategories[0].itemCount").value(2))
                .andExpect(jsonPath("$[0].subcategories[0].subcategories").isEmpty())
                .andExpect(jsonPath("$[1].slug").value("drums"))
                .andExpect(jsonPath("$[1].itemCount").value(0))
                .andExpect(jsonPath("$[1].subcategories").isEmpty());
    }

    @Test
    void stillWorksWithAnExpiredOrForgedCookie() throws Exception {
        when(categoryService.listCategories()).thenReturn(List.of());

        mvc.perform(get("/api/categories").cookie(new Cookie("AUTH_TOKEN", "not-a-valid-token")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void onlyGetIsPublic() throws Exception {
        mvc.perform(post("/api/categories"))
                .andExpect(status().isUnauthorized());
    }
}
