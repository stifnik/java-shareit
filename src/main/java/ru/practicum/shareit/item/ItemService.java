package ru.practicum.shareit.item;

import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;

import java.util.List;

public interface ItemService {
    ItemDto create(long ownerId, ItemDto dto);

    ItemDto update(long ownerId, long itemId, ItemDto dto);

    ItemDetailsDto findById(long userId, long itemId);

    List<ItemDetailsDto> findByOwner(long ownerId);

    List<ItemDto> search(long userId, String text);

    CommentDto addComment(long authorId, long itemId, CommentCreateDto dto);
}
