package ru.practicum.shareit.booking;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {
    @Mock
    private BookingRepository repository;
    @Mock
    private UserRepository users;
    @Mock
    private ItemRepository items;
    @InjectMocks
    private BookingServiceImpl service;

    private final User owner = new User(1L, "Ada", "ada@example.com");
    private final User booker = new User(2L, "Bob", "bob@example.com");
    private final Item item = new Item(8L, "Drill", "Cordless", true, owner, null);
    private final LocalDateTime start = LocalDateTime.now().plusDays(1);
    private final BookingCreateDto input = new BookingCreateDto(8L, start, start.plusHours(1));

    @Test
    void savesNewBookingWithWaitingStatus() {
        when(users.findById(2L)).thenReturn(Optional.of(booker));
        when(items.findById(8L)).thenReturn(Optional.of(item));
        when(repository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking saved = invocation.getArgument(0);
            assertThat(saved.getStatus()).isEqualTo(BookingStatus.WAITING);
            saved.setId(31L);
            return saved;
        });

        BookingDto result = service.create(2L, input);

        assertThat(result.getId()).isEqualTo(31L);
        assertThat(result.getBooker().getId()).isEqualTo(2L);
        assertThat(result.getItem().getId()).isEqualTo(8L);
        assertThat(result.getStart()).isEqualTo(start);
        assertThat(result.getEnd()).isEqualTo(input.getEnd());
    }

    @Test
    void rejectsUnknownBookerBeforeLookingUpItem() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(99L, input)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(items, repository);
    }

    @Test
    void rejectsBookingOfOwnItem() {
        when(users.findById(1L)).thenReturn(Optional.of(owner));
        when(items.findById(8L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> service.create(1L, input)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnavailableItem() {
        item.setAvailable(false);
        when(users.findById(2L)).thenReturn(Optional.of(booker));
        when(items.findById(8L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> service.create(2L, input)).isInstanceOf(BadRequestException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void ownerCanRejectWaitingBooking() {
        Booking booking = waitingBooking();
        when(repository.findById(31L)).thenReturn(Optional.of(booking));

        BookingDto result = service.decide(1L, 31L, false);

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.REJECTED);
        assertThat(result.getStatus()).isEqualTo(BookingStatus.REJECTED);
    }

    @Test
    void bookerCannotApproveOwnBooking() {
        Booking booking = waitingBooking();
        when(repository.findById(31L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.decide(2L, 31L, true)).isInstanceOf(ForbiddenException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.WAITING);
    }

    @Test
    void ownerCannotChangePreviousDecision() {
        Booking booking = waitingBooking();
        booking.setStatus(BookingStatus.APPROVED);
        when(repository.findById(31L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> service.decide(1L, 31L, false)).isInstanceOf(BadRequestException.class);
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.APPROVED);
    }

    @Test
    void checksUserBeforeLookingUpBooking() {
        when(users.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.findById(99L, 31L)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void hidesBookingFromOtherUsers() {
        when(users.existsById(3L)).thenReturn(true);
        when(repository.findById(31L)).thenReturn(Optional.of(waitingBooking()));

        assertThatThrownBy(() -> service.findById(3L, 31L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void findsWaitingBookingsForOwner() {
        when(users.existsById(1L)).thenReturn(true);
        when(repository.findByUserAndState(eq(1L), eq(true), eq("WAITING"), any(LocalDateTime.class)))
                .thenReturn(List.of(waitingBooking()));

        assertThat(service.findByOwner(1L, BookingState.WAITING)).extracting(BookingDto::getId)
                .containsExactly(31L);
    }

    @Test
    void findsAllBookingsForBooker() {
        when(users.existsById(2L)).thenReturn(true);
        when(repository.findByUserAndState(eq(2L), eq(false), eq("ALL"), any(LocalDateTime.class)))
                .thenReturn(List.of(waitingBooking()));

        assertThat(service.findByBooker(2L, BookingState.ALL)).extracting(BookingDto::getId)
                .containsExactly(31L);
    }

    private Booking waitingBooking() {
        Booking booking = new Booking();
        booking.setId(31L);
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStart(start);
        booking.setEnd(input.getEnd());
        booking.setStatus(BookingStatus.WAITING);
        return booking;
    }
}
