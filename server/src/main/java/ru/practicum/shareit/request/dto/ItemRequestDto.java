package ru.practicum.shareit.request.dto;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class ItemRequestDto {
    private final Long id;
    private final String description;
    private final LocalDateTime created;
    private final List<Answer> items;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Answer {
        private final Long id;
        private final String name;
        private final Long ownerId;
    }
}
