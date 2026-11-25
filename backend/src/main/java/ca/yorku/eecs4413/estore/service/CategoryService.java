package ca.yorku.eecs4413.estore.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.CategoryDao;
import ca.yorku.eecs4413.estore.model.Category;

/** Part of the catalog component: the store's sections and subcategories, with item counts. */
@Service
public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    /**
     * Every store section in display order, each with its subcategories (also in display order)
     * and item counts. A section's count includes its subcategories' items. Sections with no
     * items are still listed, with a count of 0, so the shop floor always has all its hotspots.
     */
    public List<CategorySummary> listCategories() {
        List<Category> all = categoryDao.findAll(); // already in display order
        Map<Long, Integer> counts = categoryDao.countActiveItems();

        Map<Long, List<CategorySummary>> subcategoriesBySection = new LinkedHashMap<>();
        for (Category c : all) {
            if (c.parentId() != null) {
                subcategoriesBySection.computeIfAbsent(c.parentId(), id -> new ArrayList<>())
                        .add(new CategorySummary(c, counts.getOrDefault(c.id(), 0), List.of()));
            }
        }

        List<CategorySummary> sections = new ArrayList<>();
        for (Category c : all) {
            if (c.parentId() == null) {
                List<CategorySummary> subs = subcategoriesBySection.getOrDefault(c.id(), List.of());
                int total = counts.getOrDefault(c.id(), 0)
                        + subs.stream().mapToInt(CategorySummary::itemCount).sum();
                sections.add(new CategorySummary(c, total, subs));
            }
        }
        return sections;
    }
}
