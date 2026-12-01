package ca.yorku.eecs4413.estore.dao;

import java.util.List;
import java.util.Optional;

import ca.yorku.eecs4413.estore.model.Bestseller;
import ca.yorku.eecs4413.estore.model.Item;
import ca.yorku.eecs4413.estore.model.ItemSearch;
import ca.yorku.eecs4413.estore.model.ItemSort;
import ca.yorku.eecs4413.estore.model.NewItem;

/** Data access for the {@code items} table. */
public interface ItemDao {

    /** Every item that is shown in the catalog (hidden items are left out), ordered by id. */
    List<Item> findAll();

    /**
     * One page of the catalog items matching {@code search}, in the given order. Ties are
     * broken by name and then id, so pages never overlap. Hidden items are always left out.
     */
    List<Item> search(ItemSearch search, ItemSort sort, int limit, int offset);

    /** How many items {@link #search} matches in total, for paging. */
    long count(ItemSearch search);

    /**
     * The distinct brands of the catalog items matching {@code search}, in alphabetical order
     * (ignoring case). Used for the brand menu, so usually only the category is set.
     */
    List<String> findBrands(ItemSearch search);

    /**
     * The distinct models of the catalog items matching {@code search}, in alphabetical order
     * (ignoring case). Items without a model are left out.
     */
    List<String> findModels(ItemSearch search);

    /**
     * Up to {@code limit} in-stock catalog items, best sellers first: most units in paid orders,
     * then the newest. Items that never sold fill any places left, so the list is only short when
     * the catalog is.
     */
    List<Bestseller> findBestsellers(int limit);

    /** The item with this id, hidden or not, or empty if there is none. */
    Optional<Item> findById(long id);

    /** The item with this id if it is shown in the catalog, or empty if it is hidden or missing. */
    Optional<Item> findActiveById(long id);

    /** The item with this SKU, hidden or not, or empty if there is none. */
    Optional<Item> findBySku(String sku);

    /**
     * Adds a product. Throws {@code DuplicateKeyException} if the SKU is taken; the service
     * turns that into a 409. The starting stock is not logged here: the caller writes the
     * {@code INITIAL} row with {@link InventoryLogDao#insert}, in the same transaction.
     *
     * @return the new item's id
     */
    long insert(NewItem item);

    /**
     * Adds {@code delta} (negative to remove) to the item's stock in a single statement, so
     * two shoppers cannot both buy the last unit.
     *
     * @return the new stock level, or empty if there is no such item or the stock would drop
     *         below 0 (nothing is changed in that case)
     */
    Optional<Integer> adjustQuantity(long itemId, int delta);

    /** Shows or hides an item in the catalog. Returns false if there is no such item. */
    boolean setActive(long itemId, boolean active);
}
