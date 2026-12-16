package ru.practicum.shareit.item;

import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto.BookingDates;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.user.User;

import java.util.List;

public final class ItemMapper {
    private ItemMapper() {
    }

    public static ItemDto toItemDto(Item item) {
        ItemRequest request = item.getRequest();
        Long requestId = request == null ? null : request.getId();
        return new ItemDto(item.getId(), item.getName(), item.getDescription(), item.isAvailable(), requestId);
    }

    public static Item toItem(ItemDto dto, User owner, ItemRequest request) {
        return new Item(null, dto.getName(), dto.getDescription(), dto.getAvailable(), owner, request);
    }

    public static ItemDetailsDto toItemDetailsDto(Item item, List<CommentDto> comments, Booking lastBooking,
                                                  Booking nextBooking) {
        return new ItemDetailsDto(toItemDto(item), comments, toBookingDates(lastBooking), toBookingDates(nextBooking));
    }

    private static BookingDates toBookingDates(Booking booking) {
        if (booking == null) {
            return null;
        }
        return new BookingDates(booking.getId(), booking.getBooker().getId(), booking.getStart(), booking.getEnd());
    }
}
