package ca.yorku.eecs4413.estore.dao.jdbc;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import ca.yorku.eecs4413.estore.model.ItemSearch;

/**
 * Checks the catalog search's WHERE clause without a database: which conditions are added,
 * and that everything the user typed is a bound parameter, never part of the SQL text.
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
    void likeWildcardsInKeywordsAreEscaped() {
        JdbcItemDao.Where where = JdbcItemDao.where(new ItemSearch(null, null, null, List.of("100%", "a_b")));

        assertThat(where.params()).containsExactly("%100\\%%", "%a\\_b%");
    }
}
