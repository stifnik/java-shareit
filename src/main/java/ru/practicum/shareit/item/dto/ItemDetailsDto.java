package ru.practicum.shareit.item.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
public class ItemDetailsDto extends ItemDto {
    private final List<CommentDto> comments;
    private final BookingDates lastBooking;
    private final BookingDates nextBooking;

    public ItemDetailsDto(ItemDto item, List<CommentDto> comments) {
        this(item, comments, null, null);
    }

    public ItemDetailsDto(ItemDto item, List<CommentDto> comments, BookingDates lastBooking,
                          BookingDates nextBooking) {
        super(item.getId(), item.getName(), item.getDescription(), item.getAvailable(), item.getRequestId());
        this.comments = List.copyOf(comments);
        this.lastBooking = lastBooking;
        this.nextBooking = nextBooking;
    }

    @Getter
    @AllArgsConstructor
    public static class BookingDates {
        private final Long id;
        private final Long bookerId;
        private final LocalDateTime start;
        private final LocalDateTime end;
    }
}
