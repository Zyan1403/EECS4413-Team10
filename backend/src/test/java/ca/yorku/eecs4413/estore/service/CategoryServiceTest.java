package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.model.Category;

/** Tests building the section tree and its counts, with the DAO mocked. */
class CategoryServiceTest {

    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Category BASSES = new Category(2L, null, "Basses", "basses", 2);
    private static final Category DRUMS = new Category(3L, null, "Drums", "drums", 3);
    private static final Category UKULELES = new Category(10L, 1L, "Ukuleles", "ukuleles", 1);
    private static final Category ACOUSTICS = new Category(11L, 1L, "Acoustic", "acoustic", 2);

    private CategoryDao categoryDao;
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryDao = mock(CategoryDao.class);
        categoryService = new CategoryService(categoryDao);
    }

    @Test
    void sectionsComeBackInDisplayOrderWithTheirCounts() {
        when(categoryDao.findAll()).thenReturn(List.of(GUITARS, BASSES, DRUMS));
        when(categoryDao.countActiveItems()).thenReturn(Map.of(1L, 6, 2L, 5, 3L, 4));

        List<CategorySummary> sections = categoryService.listCategories();

        assertThat(sections).extracting(s -> s.category().slug()).containsExactly("guitars", "basses", "drums");
        assertThat(sections).extracting(CategorySummary::itemCount).containsExactly(6, 5, 4);
        assertThat(sections).allSatisfy(s -> assertThat(s.subcategories()).isEmpty());
    }

    @Test
    void sectionWithNoItemsIsStillListedWithZero() {
        when(categoryDao.findAll()).thenReturn(List.of(GUITARS, DRUMS));
        when(categoryDao.countActiveItems()).thenReturn(Map.of(1L, 6));

        List<CategorySummary> sections = categoryService.listCategories();

        assertThat(sections).hasSize(2);
        assertThat(sections.get(1).itemCount()).isZero();
    }

    @Test
    void subcategoriesAreNestedAndCountTowardsTheirSection() {
        // findAll is in display order, so subcategories may come before or after their section
        when(categoryDao.findAll()).thenReturn(List.of(UKULELES, GUITARS, ACOUSTICS, BASSES));
        when(categoryDao.countActiveItems()).thenReturn(Map.of(1L, 6, 10L, 2, 11L, 3));

        List<CategorySummary> sections = categoryService.listCategories();

        assertThat(sections).extracting(s -> s.category().slug()).containsExactly("guitars", "basses");
        CategorySummary guitars = sections.get(0);
        assertThat(guitars.itemCount()).isEqualTo(11);
        assertThat(guitars.subcategories()).extracting(s -> s.category().slug())
                .containsExactly("ukuleles", "acoustic");
        assertThat(guitars.subcategories()).extracting(CategorySummary::itemCount).containsExactly(2, 3);
    }

    @Test
    void noCategoriesGivesAnEmptyList() {
        when(categoryDao.findAll()).thenReturn(List.of());
        when(categoryDao.countActiveItems()).thenReturn(Map.of());

        assertThat(categoryService.listCategories()).isEmpty();
    }
}
