package ru.practicum.shareit.booking.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import ru.practicum.shareit.booking.BookingStatus;

import java.time.LocalDateTime;

@Getter
@AllArgsConstructor
public class BookingDto {
    private final Long id;
    private final LocalDateTime start;
    private final LocalDateTime end;
    private final ItemDto item;
    private final BookerDto booker;
    private final BookingStatus status;

    @Getter
    @AllArgsConstructor
    public static class ItemDto {
        private final Long id;
        private final String name;
    }

    @Getter
    @AllArgsConstructor
    public static class BookerDto {
        private final Long id;
    }
}
