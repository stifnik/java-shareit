package ru.practicum.shareit.booking;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.BadRequestException;

import java.util.List;

@RestController
@RequestMapping(path = "/bookings")
@RequiredArgsConstructor
public class BookingController {
    private static final String USER_ID_HEADER = "X-Sharer-User-Id";

    private final BookingService service;

    @PostMapping
    public BookingDto create(@RequestHeader(USER_ID_HEADER) long bookerId, @Valid @RequestBody BookingCreateDto dto) {
        return service.create(bookerId, dto);
    }

    @PatchMapping("/{bookingId}")
    public BookingDto decide(@RequestHeader(USER_ID_HEADER) long ownerId, @PathVariable long bookingId,
                             @RequestParam String approved) {
        boolean isApproved = "true".equals(approved);
        if (!isApproved && !"false".equals(approved)) {
            throw new BadRequestException("approved must be true or false");
        }
        return service.decide(ownerId, bookingId, isApproved);
    }

    @GetMapping("/{bookingId}")
    public BookingDto findById(@RequestHeader(USER_ID_HEADER) long userId, @PathVariable long bookingId) {
        return service.findById(userId, bookingId);
    }

    @GetMapping
    public List<BookingDto> findByBooker(@RequestHeader(USER_ID_HEADER) long bookerId,
                                        @RequestParam(defaultValue = "ALL") String state) {
        return service.findByBooker(bookerId, BookingState.parse(state));
    }

    @GetMapping("/owner")
    public List<BookingDto> findByOwner(@RequestHeader(USER_ID_HEADER) long ownerId,
                                       @RequestParam(defaultValue = "ALL") String state) {
        return service.findByOwner(ownerId, BookingState.parse(state));
    }
}
