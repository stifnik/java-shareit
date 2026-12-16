package ru.practicum.shareit.booking;

import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;

import java.util.List;

public interface BookingService {
    BookingDto create(long bookerId, BookingCreateDto dto);

    BookingDto decide(long ownerId, long bookingId, boolean approved);

    BookingDto findById(long userId, long bookingId);

    List<BookingDto> findByBooker(long bookerId, BookingState state);

    List<BookingDto> findByOwner(long ownerId, BookingState state);
}
