package ru.practicum.shareit.booking;

import ru.practicum.shareit.exception.BadRequestException;

public enum BookingState {
    ALL,
    CURRENT,
    PAST,
    FUTURE,
    WAITING,
    REJECTED;

    public static BookingState parse(String state) {
        try {
            return valueOf(state);
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Unknown state: " + state);
        }
    }
}
