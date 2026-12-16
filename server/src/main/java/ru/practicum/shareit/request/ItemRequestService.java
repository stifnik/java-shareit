package ru.practicum.shareit.request;

import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import java.util.List;

public interface ItemRequestService {
    ItemRequestDto create(long userId, ItemRequestCreateDto dto);

    List<ItemRequestDto> findOwn(long userId);

    List<ItemRequestDto> findOthers(long userId);

    ItemRequestDto findById(long userId, long requestId);
}
