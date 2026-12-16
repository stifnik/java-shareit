package ru.practicum.shareit.booking;

import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;

public final class BookingMapper {
    private BookingMapper() {
    }

    public static Booking toBooking(BookingCreateDto dto, Item item, User booker) {
        Booking booking = new Booking();
        booking.setStart(dto.getStart());
        booking.setEnd(dto.getEnd());
        booking.setItem(item);
        booking.setBooker(booker);
        return booking;
    }

    public static BookingDto toBookingDto(Booking booking) {
        Item item = booking.getItem();
        return new BookingDto(booking.getId(), booking.getStart(), booking.getEnd(),
                new BookingDto.ItemDto(item.getId(), item.getName()),
                new BookingDto.BookerDto(booking.getBooker().getId()), booking.getStatus());
    }
}
