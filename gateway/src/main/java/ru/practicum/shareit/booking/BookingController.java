package ru.practicum.shareit.booking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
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

import static ru.practicum.shareit.client.BaseClient.USER_ID_HEADER;

@RestController
@RequiredArgsConstructor
@RequestMapping("/bookings")
public class BookingController {
    private final BookingClient client;

    @PostMapping
    public ResponseEntity<Object> create(@RequestHeader(USER_ID_HEADER) @Positive long userId,
                                         @Valid @RequestBody BookingCreateDto dto) {
        return client.create(userId, dto);
    }

    @PatchMapping("/{bookingId}")
    public ResponseEntity<Object> decide(@RequestHeader(USER_ID_HEADER) @Positive long userId,
                                         @PathVariable @Positive long bookingId,
                                         @RequestParam boolean approved) {
        return client.decide(userId, bookingId, approved);
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<Object> findById(@RequestHeader(USER_ID_HEADER) @Positive long userId,
                                           @PathVariable @Positive long bookingId) {
        return client.findById(userId, bookingId);
    }

    @GetMapping
    public ResponseEntity<Object> findByBooker(@RequestHeader(USER_ID_HEADER) @Positive long userId,
                                               @RequestParam(defaultValue = "ALL") BookingState state) {
        return client.findByBooker(userId, state);
    }

    @GetMapping("/owner")
    public ResponseEntity<Object> findByOwner(@RequestHeader(USER_ID_HEADER) @Positive long userId,
                                              @RequestParam(defaultValue = "ALL") BookingState state) {
        return client.findByOwner(userId, state);
    }
}
