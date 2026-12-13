package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookingServiceImpl implements BookingService {
    private final BookingRepository repository;
    private final ItemRepository items;
    private final UserRepository users;

    @Override
    @Transactional
    public BookingDto create(long bookerId, BookingCreateDto dto) {
        LocalDateTime start = dto.getStart();
        LocalDateTime end = dto.getEnd();
        if (start.isBefore(LocalDateTime.now()) || !end.isAfter(start)) {
            throw new BadRequestException("Booking must start in the future and end after it starts");
        }
        User booker = users.findById(bookerId).orElseThrow(() -> userNotFound(bookerId));
        Item item = items.findById(dto.getItemId())
                .orElseThrow(() -> new NotFoundException("Item " + dto.getItemId() + " was not found"));
        if (item.getOwner().getId() == bookerId) {
            throw new NotFoundException("Item " + item.getId() + " is not available to this booker");
        }
        if (!item.isAvailable()) {
            throw new BadRequestException("Item " + item.getId() + " is unavailable for booking");
        }

        Booking booking = new Booking();
        booking.setStart(start);
        booking.setEnd(end);
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStatus(BookingStatus.WAITING);
        return toDto(repository.save(booking));
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public BookingDto decide(long ownerId, long bookingId, boolean approved) {
        Booking booking = findBooking(bookingId);
        if (booking.getItem().getOwner().getId() != ownerId) {
            throw new ForbiddenException("Only the item owner can approve or reject a booking");
        }
        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new BadRequestException("Booking " + bookingId + " has already been decided");
        }
        booking.setStatus(approved ? BookingStatus.APPROVED : BookingStatus.REJECTED);
        return toDto(booking);
    }

    @Override
    public BookingDto findById(long userId, long bookingId) {
        Booking booking = findBooking(bookingId);
        if (booking.getBooker().getId() != userId && booking.getItem().getOwner().getId() != userId) {
            throw bookingNotFound(bookingId);
        }
        return toDto(booking);
    }

    @Override
    public List<BookingDto> findByBooker(long bookerId, BookingState state) {
        return findByUserAndState(bookerId, state, false);
    }

    @Override
    public List<BookingDto> findByOwner(long ownerId, BookingState state) {
        return findByUserAndState(ownerId, state, true);
    }

    private Booking findBooking(long bookingId) {
        return repository.findById(bookingId).orElseThrow(() -> bookingNotFound(bookingId));
    }

    private List<BookingDto> findByUserAndState(long userId, BookingState state, boolean forOwner) {
        if (!users.existsById(userId)) {
            throw userNotFound(userId);
        }
        return repository.findByUserAndState(userId, forOwner, state.name(), LocalDateTime.now()).stream()
                .map(BookingServiceImpl::toDto)
                .toList();
    }

    private static BookingDto toDto(Booking booking) {
        Item item = booking.getItem();
        return new BookingDto(booking.getId(), booking.getStart(), booking.getEnd(),
                new BookingDto.ItemDto(item.getId(), item.getName()),
                new BookingDto.BookerDto(booking.getBooker().getId()), booking.getStatus());
    }

    private NotFoundException userNotFound(long id) {
        return new NotFoundException("User " + id + " was not found");
    }

    private NotFoundException bookingNotFound(long id) {
        return new NotFoundException("Booking " + id + " was not found");
    }
}
