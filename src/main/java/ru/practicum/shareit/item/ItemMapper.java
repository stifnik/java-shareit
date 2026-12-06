package ru.practicum.shareit.item;

import ru.practicum.shareit.exception.BlankFieldException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.user.User;

public final class ItemMapper {
    private ItemMapper() {
    }

    public static ItemDto toItemDto(Item item) {
        ItemRequest request = item.getRequest();
        Long requestId = request == null ? null : request.getId();
        return new ItemDto(item.getId(), item.getName(), item.getDescription(), item.isAvailable(), requestId);
    }

    public static Item toItem(ItemDto dto, User owner) {
        return new Item(null, dto.getName(), dto.getDescription(), dto.getAvailable(), owner, null);
    }

    public static Item updateItemFields(Item item, ItemDto changes) {
        Item updated = new Item(item.getId(), item.getName(), item.getDescription(), item.isAvailable(),
                item.getOwner(), item.getRequest());
        String name = changes.getName();
        if (name != null) {
            if (name.isBlank()) {
                throw new BlankFieldException("name");
            }
            updated.setName(name);
        }
        String description = changes.getDescription();
        if (description != null) {
            if (description.isBlank()) {
                throw new BlankFieldException("description");
            }
            updated.setDescription(description);
        }
        if (changes.getAvailable() != null) {
            updated.setAvailable(changes.getAvailable());
        }
        return updated;
    }
}
