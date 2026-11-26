package ca.yorku.eecs4413.estore.model;

import java.util.List;

/**
 * The options for the catalog's filter menus: every brand and model among the items shown in
 * the catalog, each listed once in alphabetical order.
 */
public record ItemFacets(List<String> brands, List<String> models) {

    public ItemFacets {
        brands = List.copyOf(brands);
        models = List.copyOf(models);
    }
}
