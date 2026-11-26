package ca.yorku.eecs4413.estore.controller.dto;

import java.util.List;

import ca.yorku.eecs4413.estore.model.ItemFacets;

/**
 * The Facets shape from the API contract:
 * {@code { "brands": ["Fender", "Gibson"], "models": ["Les Paul Standard 50s", "Player II"] }}.
 */
public record FacetsResponse(List<String> brands, List<String> models) {

    public static FacetsResponse from(ItemFacets facets) {
        return new FacetsResponse(facets.brands(), facets.models());
    }
}
