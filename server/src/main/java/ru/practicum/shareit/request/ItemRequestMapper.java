package ru.practicum.shareit.request;

import ru.practicum.shareit.item.ItemRepository.RequestAnswer;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestDto.Answer;
import ru.practicum.shareit.user.User;

import java.time.LocalDateTime;
import java.util.List;

public final class ItemRequestMapper {
    private ItemRequestMapper() {
    }

    public static ItemRequest toItemRequest(ItemRequestCreateDto dto, User requestor, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setDescription(dto.getDescription());
        request.setRequestor(requestor);
        request.setCreated(created);
        return request;
    }

    public static ItemRequestDto toItemRequestDto(ItemRequest request, List<Answer> answers) {
        return new ItemRequestDto(request.getId(), request.getDescription(), request.getCreated(), answers);
    }

    public static Answer toAnswer(RequestAnswer item) {
        return new Answer(item.getId(), item.getName(), item.getOwnerId());
    }
}
