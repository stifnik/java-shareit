package ru.practicum.shareit.booking;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.client.BaseClient;

import java.util.Map;

@Service
public class BookingClient extends BaseClient {
    private static final String API_PREFIX = "/bookings";

    public BookingClient(RestTemplate rest) {
        super(rest);
    }

    public ResponseEntity<Object> create(long userId, BookingCreateDto dto) {
        return post(API_PREFIX, userId, dto);
    }

    public ResponseEntity<Object> decide(long userId, long bookingId, boolean approved) {
        return patch(API_PREFIX + "/" + bookingId + "?approved=" + approved, userId, null);
    }

    public ResponseEntity<Object> findById(long userId, long bookingId) {
        return get(API_PREFIX + "/" + bookingId, userId);
    }

    public ResponseEntity<Object> findByBooker(long userId, BookingState state) {
        return get(API_PREFIX + "?state={state}", userId, Map.of("state", state.name()));
    }

    public ResponseEntity<Object> findByOwner(long userId, BookingState state) {
        return get(API_PREFIX + "/owner?state={state}", userId, Map.of("state", state.name()));
    }
}
