package ca.yorku.eecs4413.estore.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Item;

/** Tests the service on its own by replacing the DAO with a mock, so no database is needed. */
class CatalogServiceTest {

    private static final Item GUITAR = new Item(1L, "GTR-001", "Stratocaster", "Solid-body electric guitar",
            "Guitars", "Fender", "Player II", new BigDecimal("1099.99"), 4, "/images/GTR-001.png");

    private ItemDao itemDao;
    private CatalogService catalogService;

    @BeforeEach
    void setUp() {
        itemDao = mock(ItemDao.class);
        catalogService = new CatalogService(itemDao);
    }

    @Test
    void listItemsReturnsWhatTheDaoFinds() {
        when(itemDao.findAll()).thenReturn(List.of(GUITAR));

        assertThat(catalogService.listItems()).containsExactly(GUITAR);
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
