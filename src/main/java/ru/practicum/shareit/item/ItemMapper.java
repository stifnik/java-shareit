package ru.practicum.shareit.item;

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
        if (changes.getName() != null) {
            updated.setName(changes.getName());
        }
        if (changes.getDescription() != null) {
            updated.setDescription(changes.getDescription());
        }
        if (changes.getAvailable() != null) {
            updated.setAvailable(changes.getAvailable());
        }
        return updated;
    }
}
