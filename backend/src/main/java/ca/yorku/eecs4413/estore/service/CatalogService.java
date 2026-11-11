package ca.yorku.eecs4413.estore.service;

import java.util.List;

import org.springframework.stereotype.Service;

import ca.yorku.eecs4413.estore.dao.ItemDao;
import ca.yorku.eecs4413.estore.model.Item;

/** Catalog component: browsing products and viewing product details. */
@Service
public class CatalogService {

    private final ItemDao itemDao;

    public CatalogService(ItemDao itemDao) {
        this.itemDao = itemDao;
    }

    public List<Item> listItems() {
        return itemDao.findAll();
    }

    /** @throws NotFoundException if no item has this id */
    public Item getItem(long id) {
        return itemDao.findById(id)
                .orElseThrow(() -> new NotFoundException("Item " + id + " not found"));
    }
}
