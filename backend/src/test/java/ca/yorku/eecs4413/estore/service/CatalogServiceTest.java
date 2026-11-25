package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Category;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemSearch;

/** Tests the service on its own by replacing the DAO with a mock, so no database is needed. */
class CatalogServiceTest {

    private static final Category GUITARS = new Category(1L, null, "Guitars", "guitars", 1);
    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            GUITARS, "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.jpg");

    private ItemDao itemDao;
    private CatalogService catalogService;

    @BeforeEach
    void setUp() {
        itemDao = mock(ItemDao.class);
        catalogService = new CatalogService(itemDao);
    }

    /** Runs a search and returns what the service asked the DAO for. */
    private ItemSearch searched(String category, String brand, String model, String q) {
        when(itemDao.search(any(), anyInt(), anyInt())).thenReturn(List.of(GUITAR));
        catalogService.searchItems(category, brand, model, q, 0, 20);
        ArgumentCaptor<ItemSearch> search = ArgumentCaptor.forClass(ItemSearch.class);
        verify(itemDao).search(search.capture(), anyInt(), anyInt());
        return search.getValue();
    }

    @Test
    void noFiltersSearchesEverything() {
        assertThat(searched(null, null, null, null)).isEqualTo(ItemSearch.everything());
    }

    @Test
    void blankFiltersCountAsNoFilter() {
        assertThat(searched(" ", "", "  ", "   ")).isEqualTo(ItemSearch.everything());
    }

    @Test
    void filtersAreTrimmedAndKeywordsSplitOnSpaces() {
        ItemSearch search = searched(" guitars ", " Fender", "Player II ", "  strat   sunburst ");

        assertThat(search.categorySlug()).isEqualTo("guitars");
        assertThat(search.brand()).isEqualTo("Fender");
        assertThat(search.model()).isEqualTo("Player II");
        assertThat(search.keywords()).containsExactly("strat", "sunburst");
    }

    @Test
    void categorySlugIsMatchedInAnyCase() {
        assertThat(searched("GUITARS", null, null, null).categorySlug()).isEqualTo("guitars");
    }

    @Test
    void returnsThePageWithTotalAndUsesTheOffset() {
        when(itemDao.search(any(), anyInt(), anyInt())).thenReturn(List.of(GUITAR));
        when(itemDao.count(any())).thenReturn(33L);

        PageResult<Item> page = catalogService.searchItems(null, null, null, null, 2, 10);

        assertThat(page.content()).containsExactly(GUITAR);
        assertThat(page.totalElements()).isEqualTo(33);
        assertThat(page.totalPages()).isEqualTo(4);
        verify(itemDao).search(ItemSearch.everything(), 10, 20);
    }

    @Test
    void tooLongQueryIsRejectedBeforeTheDatabase() {
        String longQuery = "a".repeat(CatalogService.MAX_QUERY_LENGTH + 1);

        assertThatThrownBy(() -> catalogService.searchItems(null, null, null, longQuery, 0, 20))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("q: must be at most 100 characters");
        verify(itemDao, never()).search(any(), anyInt(), anyInt());
    }

    @Test
    void badPagingIsRejected() {
        assertThatThrownBy(() -> catalogService.searchItems(null, null, null, null, -1, 20))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> catalogService.searchItems(null, null, null, null, 0, 101))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getItemReturnsTheItem() {
        when(itemDao.findActiveById(1L)).thenReturn(Optional.of(GUITAR));

        assertThat(catalogService.getItem(1L)).isEqualTo(GUITAR);
    }

    @Test
    void getItemThrowsNotFoundForUnknownId() {
        when(itemDao.findActiveById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.getItem(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getItemThrowsNotFoundForHiddenItem() {
        // findActiveById is empty for a hidden item even though findById would still find it
        when(itemDao.findById(2L)).thenReturn(Optional.of(GUITAR));
        when(itemDao.findActiveById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> catalogService.getItem(2L))
                .isInstanceOf(NotFoundException.class);
    }
}
