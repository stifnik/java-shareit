package ru.practicum.shareit.item;

import org.springframework.stereotype.Repository;
import ru.practicum.shareit.item.model.Item;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryItemRepository implements ItemRepository {
    private final Map<Long, Item> items = new LinkedHashMap<>();
    private long nextId = 1;

    @Override
    public Item save(Item item) {
        Item saved = new Item(nextId++, item.getName(), item.getDescription(), item.isAvailable(),
                item.getOwner(), item.getRequest());
        items.put(saved.getId(), saved);
        return saved;
    }

    @Override
    public void update(Item item) {
        items.put(item.getId(), item);
    }

    @Override
    public Optional<Item> findById(long itemId) {
        return Optional.ofNullable(items.get(itemId));
    }

    @Override
    public List<Item> findByOwnerId(long ownerId) {
        return items.values().stream()
                .filter(item -> item.getOwner().getId() == ownerId)
                .toList();
    }

    @Override
    public List<Item> findAvailableByText(String text) {
        String query = text.toLowerCase(Locale.ROOT);
        return items.values().stream()
                .filter(Item::isAvailable)
                .filter(item -> item.getName().toLowerCase(Locale.ROOT).contains(query)
                        || item.getDescription().toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    @Override
    public void deleteByOwnerId(long ownerId) {
        for (Item item : findByOwnerId(ownerId)) {
            items.remove(item.getId());
        }
    }
}
