package ru.practicum.shareit.item;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.practicum.shareit.item.model.Item;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {
    List<Item> findByOwner_IdOrderById(long ownerId);

    @Query("select i from Item i where i.available = true "
            + "and (lower(i.name) like lower(?1) escape '!' "
            + "or lower(i.description) like lower(?1) escape '!') order by i.id")
    List<Item> findAvailableByText(String pattern);
}
