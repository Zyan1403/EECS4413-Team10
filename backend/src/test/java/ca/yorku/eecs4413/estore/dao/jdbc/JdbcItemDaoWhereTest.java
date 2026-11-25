package ca.yorku.eecs4413.estore.dao.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.model.ItemSearch;
import ca.yorku.eecs4413.estore.model.ItemSort;

/**
 * Checks the catalog search's SQL without a database: which WHERE conditions are added, that
 * everything the user typed is a bound parameter, and that each sort has a fixed ORDER BY.
 */
class JdbcItemDaoWhereTest {

    @Test
    void noFiltersOnlyHidesHiddenItems() {
        JdbcItemDao.Where where = JdbcItemDao.where(ItemSearch.everything());

        assertThat(where.sql()).isEqualTo("WHERE i.active");
        assertThat(where.params()).isEmpty();
    }

    @Test
    void categoryMatchesTheSectionOrItsSubcategories() {
        JdbcItemDao.Where where = JdbcItemDao.where(new ItemSearch("guitars", null, null, List.of()));

        assertThat(where.sql()).contains("(c.slug = ? OR parent.slug = ?)");
        assertThat(where.params()).containsExactly("guitars", "guitars");
    }

    @Test
    void everyFilterAddsAConditionAndItsParameters() {
        JdbcItemDao.Where where = JdbcItemDao.where(
                new ItemSearch("amps", "Fender", "Rumble 40", List.of("bass", "combo")));

        assertThat(where.sql())
                .contains("lower(i.brand) = lower(?)")
                .contains("lower(i.model) = lower(?)");
        assertThat(where.sql().split("ILIKE \\?", -1)).hasSize(3); // one per keyword
        assertThat(where.params()).containsExactly("amps", "amps", "Fender", "Rumble 40", "%bass%", "%combo%");
    }

    @Test
    void typedTextNeverEntersTheSql() {
        String attack = "'; DROP TABLE items; --";
        JdbcItemDao.Where where = JdbcItemDao.where(new ItemSearch(attack, attack, attack, List.of(attack)));
        JdbcItemDao.Where harmless = JdbcItemDao.where(new ItemSearch("x", "x", "x", List.of("x")));

        // The SQL is the same whatever was typed; the typed text only appears as parameters.
        assertThat(where.sql()).isEqualTo(harmless.sql()).doesNotContain("DROP");
        assertThat(where.params()).contains(attack);
    }

    @Test
    void eachSortHasAFixedOrderByEndingWithTheId() {
        assertThat(JdbcItemDao.orderBy(ItemSort.NAME_ASC)).isEqualTo(" ORDER BY lower(i.name), i.id");
        assertThat(JdbcItemDao.orderBy(ItemSort.NAME_DESC)).isEqualTo(" ORDER BY lower(i.name) DESC, i.id");
        assertThat(JdbcItemDao.orderBy(ItemSort.PRICE_ASC)).isEqualTo(" ORDER BY i.price, lower(i.name), i.id");
        assertThat(JdbcItemDao.orderBy(ItemSort.PRICE_DESC)).isEqualTo(" ORDER BY i.price DESC, lower(i.name), i.id");
        for (ItemSort sort : ItemSort.values()) {
            assertThat(JdbcItemDao.orderBy(sort)).endsWith(", i.id");
        }
    }

    @Test
    void likeWildcardsInKeywordsAreEscaped() {
        JdbcItemDao.Where where = JdbcItemDao.where(new ItemSearch(null, null, null, List.of("100%", "a_b")));

        assertThat(where.params()).containsExactly("%100\\%%", "%a\\_b%");
    }
}
