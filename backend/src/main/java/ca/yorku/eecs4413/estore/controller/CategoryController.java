package ca.yorku.eecs4413.estore.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ca.yorku.eecs4413.estore.controller.dto.CategoryResponse;
import ca.yorku.eecs4413.estore.service.CategoryService;

/** Store sections for the shop floor and the catalog's category menu. Public. */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * {@code GET /api/categories}: every section in shop-floor order, with how many products
     * each has, for choosing a category to filter by (C11). Feeds the shop-floor hotspot tooltips, e.g. "Guitars · 6 items".
     */
    @GetMapping
    public List<CategoryResponse> listCategories() {
        return categoryService.listCategories().stream().map(CategoryResponse::from).toList();
    }
}
