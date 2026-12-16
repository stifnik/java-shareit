package ru.practicum.shareit;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingService;
import ru.practicum.shareit.booking.BookingState;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.request.ItemRequestService;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.DuplicateEmailException;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ShareItPersistenceTest {
    @Autowired
    private ItemRequestService requests;
    @Autowired
    private ItemRequestRepository requestRepository;
    @Autowired
    private ItemService items;
    @Autowired
    private BookingService bookings;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private UserService users;
    @Autowired
    private EntityManager entityManager;

    private long ownerId;
    private long borrowerId;
    private long visitorId;

    @BeforeEach
    void createUsers() {
        ownerId = users.create(new UserDto(null, "Ada", "ada@example.com")).getId();
        borrowerId = users.create(new UserDto(null, "Sam", "sam@example.com")).getId();
        visitorId = users.create(new UserDto(null, "Robin", "robin@example.com")).getId();
    }

    @Test
    void listsOwnRequestsNewestFirstWithTheirAnswers() {
        ItemRequestDto older = requests.create(borrowerId, new ItemRequestCreateDto("Need a drill"));
        ItemRequestDto newer = requests.create(borrowerId, new ItemRequestCreateDto("Need a plane"));
        ItemDto first = items.create(ownerId, new ItemDto(null, "Drill", "Cordless", true, older.getId()));
        ItemDto second = items.create(visitorId, new ItemDto(null, "Drill", "Corded", false, older.getId()));
        items.create(ownerId, new ItemDto(null, "Hammer", "Heavy", true, null));
        reload();

        List<ItemRequestDto> results = requests.findOwn(borrowerId);

        assertThat(results).extracting(ItemRequestDto::getId).containsExactly(newer.getId(), older.getId());
        assertThat(results.getFirst().getItems()).isEmpty();
        assertThat(results.getLast().getItems()).containsExactly(
                new ItemRequestDto.Answer(first.getId(), "Drill", ownerId),
                new ItemRequestDto.Answer(second.getId(), "Drill", visitorId));
        assertThat(results.getLast().getCreated()).isNotNull();
    }

    @Test
    void listsOnlyOtherUsersRequestsInDescendingOrderEvenWhenTimesMatch() {
        ItemRequestDto first = requests.create(ownerId, new ItemRequestCreateDto("Need a drill"));
        ItemRequestDto second = requests.create(visitorId, new ItemRequestCreateDto("Need a plane"));
        requests.create(borrowerId, new ItemRequestCreateDto("This is my own request"));
        LocalDateTime sameDate = LocalDateTime.of(2025, 1, 1, 0, 0);
        requestRepository.findById(first.getId()).orElseThrow().setCreated(sameDate);
        requestRepository.findById(second.getId()).orElseThrow().setCreated(sameDate);
        reload();

        assertThat(requests.findOthers(borrowerId)).extracting(ItemRequestDto::getId)
                .containsExactly(second.getId(), first.getId());
    }

    @Test
    void anyUserCanReadAnIndividualRequestAndItsAnswers() {
        ItemRequestDto request = requests.create(borrowerId, new ItemRequestCreateDto("Need a drill"));
        ItemDto item = items.create(ownerId, new ItemDto(null, "Drill", "Cordless", true, request.getId()));
        reload();

        ItemRequestDto result = requests.findById(visitorId, request.getId());

        assertThat(result.getDescription()).isEqualTo("Need a drill");
        assertThat(result.getItems()).containsExactly(new ItemRequestDto.Answer(item.getId(), "Drill", ownerId));
        assertThat(items.findById(visitorId, item.getId()).getRequestId()).isEqualTo(request.getId());
        assertThatThrownBy(() -> requests.findById(visitorId, -1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void createsAnItemWithoutRequestAndRejectsAMissingRequest() {
        ItemDto item = items.create(ownerId, new ItemDto(null, "Hammer", "Heavy", true, null));
        reload();

        assertThat(items.findById(visitorId, item.getId()).getRequestId()).isNull();
        assertThatThrownBy(() -> items.create(ownerId, new ItemDto(null, "Drill", "Cordless", true, -1L)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void keepsAnswerItemWhenTheRequestorIsDeleted() {
        ItemRequestDto request = requests.create(borrowerId, new ItemRequestCreateDto("Need a drill"));
        ItemDto item = items.create(ownerId, new ItemDto(null, "Drill", "Cordless", true, request.getId()));
        users.delete(borrowerId);
        reload();

        assertThat(items.findById(visitorId, item.getId()).getRequestId()).isNull();
        assertThatThrownBy(() -> requests.findById(visitorId, request.getId())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void onlyTheOwnerCanChangeAnItemWithoutRelinkingIt() {
        ItemRequestDto request = requests.create(borrowerId, new ItemRequestCreateDto("Need a drill"));
        long itemId = items.create(ownerId, new ItemDto(null, "Drill", "Cordless", true, request.getId())).getId();

        ItemDto updated = items.update(ownerId, itemId, new ItemDto(null, null, "With a battery", false, null));
        reload();

        assertThat(updated.getName()).isEqualTo("Drill");
        assertThat(updated.getAvailable()).isFalse();
        ItemDetailsDto stored = items.findById(visitorId, itemId);
        assertThat(stored.getRequestId()).isEqualTo(request.getId());
        assertThat(stored.getDescription()).isEqualTo("With a battery");
        assertThatThrownBy(() -> items.update(visitorId, itemId, new ItemDto(null, "Mine", null, null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void searchesAvailableItemsCaseInsensitivelyAndEscapesSqlWildcards() {
        long matched = items.create(ownerId, new ItemDto(null, "Drill 10%_off", "Cordless", true, null)).getId();
        items.create(ownerId, new ItemDto(null, "DRILL", "10%_off", false, null));
        items.create(ownerId, new ItemDto(null, "Drill 10XYoff", "Corded", true, null));
        reload();

        assertThat(items.search(visitorId, "dRiLl 10%_OFF")).extracting(ItemDto::getId).containsExactly(matched);
        assertThat(items.search(visitorId, " ")).isEmpty();
    }

    @Test
    void ownerItemsContainCommentsAndNearestApprovedBookings() {
        long itemId = makeDrill(true);
        long secondId = items.create(ownerId, new ItemDto(null, "Saw", "Hand saw", true, null)).getId();
        LocalDateTime now = LocalDateTime.now();
        addBooking(itemId, now.minusDays(7), BookingStatus.APPROVED);
        Booking last = addBooking(itemId, now.minusDays(2), BookingStatus.APPROVED);
        addBooking(itemId, now.minusDays(1), BookingStatus.REJECTED);
        Booking next = addBooking(itemId, now.plusDays(2), BookingStatus.APPROVED);
        addBooking(itemId, now.plusDays(7), BookingStatus.APPROVED);
        items.addComment(borrowerId, itemId, new CommentCreateDto("Works well"));
        reload();

        List<ItemDetailsDto> result = items.findByOwner(ownerId);

        assertThat(result).extracting(ItemDto::getId).containsExactly(itemId, secondId);
        ItemDetailsDto drill = result.getFirst();
        assertThat(drill.getComments()).extracting(CommentDto::getText).containsExactly("Works well");
        assertThat(drill.getLastBooking().getId()).isEqualTo(last.getId());
        assertThat(drill.getNextBooking().getId()).isEqualTo(next.getId());
        assertThat(result.getLast().getLastBooking()).isNull();
        assertThat(items.findByOwner(visitorId)).isEmpty();
        ItemDetailsDto ownerView = items.findById(ownerId, itemId);
        assertThat(ownerView.getLastBooking().getId()).isEqualTo(last.getId());
        assertThat(ownerView.getNextBooking().getId()).isEqualTo(next.getId());
        ItemDetailsDto visitorView = items.findById(visitorId, itemId);
        assertThat(visitorView.getLastBooking()).isNull();
        assertThat(visitorView.getNextBooking()).isNull();
    }

    @Test
    void onlyBorrowerWithCompletedApprovedBookingCanComment() {
        long itemId = makeDrill(true);
        addBooking(itemId, LocalDateTime.now().minusDays(2), BookingStatus.REJECTED);
        addBooking(itemId, LocalDateTime.now().plusDays(2), BookingStatus.APPROVED);

        assertThatThrownBy(() -> items.addComment(borrowerId, itemId, new CommentCreateDto("Too early")))
                .isInstanceOf(BadRequestException.class);

        addBooking(itemId, LocalDateTime.now().minusDays(2), BookingStatus.APPROVED);
        CommentDto comment = items.addComment(borrowerId, itemId, new CommentCreateDto("Works well"));
        reload();

        assertThat(comment.getAuthorName()).isEqualTo("Sam");
        assertThat(items.findById(visitorId, itemId).getComments()).extracting(CommentDto::getId)
                .containsExactly(comment.getId());
    }

    @Test
    void createsBookingAndPersistsOnlyAnOwnersDecision() {
        long itemId = makeDrill(true);
        LocalDateTime start = LocalDateTime.now().plusHours(2);
        BookingDto created = bookings.create(borrowerId, new BookingCreateDto(itemId, start, start.plusHours(1)));
        assertThat(created.getStatus()).isEqualTo(BookingStatus.WAITING);

        assertThatThrownBy(() -> bookings.decide(visitorId, created.getId(), true))
                .isInstanceOf(ForbiddenException.class);
        bookings.decide(ownerId, created.getId(), true);
        reload();

        assertThat(bookings.findById(ownerId, created.getId()).getStatus()).isEqualTo(BookingStatus.APPROVED);
        assertThat(bookings.findById(borrowerId, created.getId()).getItem().getId()).isEqualTo(itemId);
        assertThatThrownBy(() -> bookings.findById(visitorId, created.getId())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> bookings.decide(ownerId, created.getId(), false))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsOwnUnavailableAndMissingItemsForBooking() {
        LocalDateTime start = LocalDateTime.now().plusHours(2);
        BookingCreateDto booking = new BookingCreateDto(makeDrill(false), start, start.plusHours(1));

        assertThatThrownBy(() -> bookings.create(ownerId, booking)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> bookings.create(borrowerId, booking)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> bookings.create(-1L, booking)).isInstanceOf(NotFoundException.class);
        booking.setItemId(-1L);
        assertThatThrownBy(() -> bookings.create(borrowerId, booking)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void findsBookingsForOwnerAndBookerByStatusAndTime() {
        long itemId = makeDrill(true);
        LocalDateTime now = LocalDateTime.now();
        Booking past = addBooking(itemId, now.minusDays(2), BookingStatus.APPROVED);
        Booking current = addBooking(itemId, now.minusMinutes(30), BookingStatus.APPROVED);
        Booking future = addBooking(itemId, now.plusDays(2), BookingStatus.WAITING);
        Booking rejected = addBooking(itemId, now.plusDays(3), BookingStatus.REJECTED);
        reload();

        assertThat(bookings.findByBooker(borrowerId, BookingState.ALL)).extracting(BookingDto::getId)
                .containsExactly(rejected.getId(), future.getId(), current.getId(), past.getId());
        assertThat(bookings.findByBooker(borrowerId, BookingState.PAST)).extracting(BookingDto::getId)
                .containsExactly(past.getId());
        assertThat(bookings.findByBooker(borrowerId, BookingState.CURRENT)).extracting(BookingDto::getId)
                .containsExactly(current.getId());
        assertThat(bookings.findByOwner(ownerId, BookingState.FUTURE)).extracting(BookingDto::getId)
                .containsExactly(rejected.getId(), future.getId());
        assertThat(bookings.findByOwner(ownerId, BookingState.WAITING)).extracting(BookingDto::getId)
                .containsExactly(future.getId());
        assertThat(bookings.findByOwner(ownerId, BookingState.REJECTED)).extracting(BookingDto::getId)
                .containsExactly(rejected.getId());
        assertThat(bookings.findByOwner(visitorId, BookingState.ALL)).isEmpty();
    }

    @Test
    void keepsEmailUniqueAcrossCreatesAndUpdates() {
        assertThatThrownBy(() -> users.create(new UserDto(null, "Other", "ADA@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
        assertThatThrownBy(() -> users.update(ownerId, new UserDto(null, null, "sam@example.com")))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void updatesAndDeletesUsers() {
        users.update(ownerId, new UserDto(null, "Ada L", null));
        users.update(ownerId, new UserDto(null, null, "ada.l@example.com"));
        users.delete(visitorId);
        reload();

        assertThat(users.findById(ownerId).getName()).isEqualTo("Ada L");
        assertThat(users.findById(ownerId).getEmail()).isEqualTo("ada.l@example.com");
        assertThat(users.findAll()).extracting(UserDto::getId).containsExactly(ownerId, borrowerId);
        assertThatThrownBy(() -> users.findById(visitorId)).isInstanceOf(NotFoundException.class);
    }

    private long makeDrill(boolean available) {
        return items.create(ownerId, new ItemDto(null, "Drill", "Cordless", available, null)).getId();
    }

    private Booking addBooking(long itemId, LocalDateTime start, BookingStatus status) {
        Booking booking = new Booking();
        booking.setItem(entityManager.getReference(Item.class, itemId));
        booking.setBooker(entityManager.getReference(User.class, borrowerId));
        booking.setStart(start);
        booking.setEnd(start.plusHours(1));
        booking.setStatus(status);
        return bookingRepository.save(booking);
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }
}
