package ca.yorku.eecs4413.estore.model;

/**
 * A store section such as "Guitars", or a subcategory such as "Ukuleles". Mirrors one row of
 * the {@code categories} table.
 *
 * @param parentId  null for a store section, the section's id for a subcategory
 * @param slug      URL-safe name, e.g. "keys-pianos"
 * @param sortOrder display order in menus and on the shop floor
 */
public record Category(
        Long id,
        Long parentId,
        String name,
        String slug,
        int sortOrder) {
}
