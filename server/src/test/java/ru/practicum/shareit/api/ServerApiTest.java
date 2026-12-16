package ru.practicum.shareit.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.practicum.shareit.booking.BookingController;
import ru.practicum.shareit.booking.BookingService;
import ru.practicum.shareit.booking.BookingState;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemController;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.ItemRequestController;
import ru.practicum.shareit.request.ItemRequestService;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.DuplicateEmailException;
import ru.practicum.shareit.user.UserController;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({ItemRequestController.class, ItemController.class, BookingController.class, UserController.class})
class ServerApiTest {
    private static final String USER_HEADER = "X-Sharer-User-Id";
    private static final LocalDateTime TIME = LocalDateTime.of(2035, 1, 2, 13, 30);
    private static final ItemDto ITEM = new ItemDto(8L, "Drill", "Electric", true, 12L);
    private static final UserDto USER = new UserDto(5L, "Ada", "ada@example.com");

    private static final ItemRequestDto ANSWERED = new ItemRequestDto(12L, "Need a drill", TIME,
            List.of(new ItemRequestDto.Answer(8L, "Drill", 5L)));
    private static final ItemDetailsDto DETAILS = new ItemDetailsDto(ITEM, List.of(), null, null);

    @Autowired
    private MockMvc mvc;
    @MockBean
    private ItemRequestService requests;
    @MockBean
    private ItemService items;
    @MockBean
    private BookingService bookings;
    @MockBean
    private UserService users;

    @Test
    void createsRequest() throws Exception {
        ItemRequestDto created = new ItemRequestDto(12L, "Need a drill", TIME, List.of());
        when(requests.create(eq(5L), any(ItemRequestCreateDto.class))).thenReturn(created);

        mvc.perform(asUser(post("/requests")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Need a drill\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.created").value("2035-01-02T13:30:00"))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void listsOwnRequests() throws Exception {
        when(requests.findOwn(5L)).thenReturn(List.of(ANSWERED));

        mvc.perform(asUser(get("/requests")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].items[0].ownerId").value(5));
    }

    @Test
    void listsOtherRequests() throws Exception {
        when(requests.findOthers(5L)).thenReturn(List.of(ANSWERED));

        mvc.perform(asUser(get("/requests/all")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].description").value("Need a drill"));
    }

    @Test
    void getsRequest() throws Exception {
        when(requests.findById(5L, 12L)).thenReturn(ANSWERED);

        mvc.perform(asUser(get("/requests/{id}", 12)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Drill"));
    }

    @Test
    void createsItemForRequest() throws Exception {
        when(items.create(eq(5L), any(ItemDto.class))).thenAnswer(invocation -> {
            ItemDto input = invocation.getArgument(1);
            return new ItemDto(ITEM.getId(), input.getName(), input.getDescription(), input.getAvailable(),
                    input.getRequestId());
        });

        mvc.perform(asUser(post("/items")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Drill\",\"description\":\"Electric\",\"available\":true,\"requestId\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value(12));
    }

    @Test
    void updatesItem() throws Exception {
        when(items.update(eq(5L), eq(8L), any(ItemDto.class))).thenReturn(ITEM);

        mvc.perform(asUser(patch("/items/{id}", 8)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void getsItem() throws Exception {
        when(items.findById(5L, 8L)).thenReturn(DETAILS);

        mvc.perform(asUser(get("/items/{id}", 8)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments").isEmpty());
    }

    @Test
    void listsOwnerItems() throws Exception {
        when(items.findByOwner(5L)).thenReturn(List.of(DETAILS));

        mvc.perform(asUser(get("/items")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(8));
    }

    @Test
    void searchesItems() throws Exception {
        when(items.search(5L, "Drill")).thenReturn(List.of(ITEM));

        mvc.perform(asUser(get("/items/search")).param("text", "Drill"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Drill"));
    }

    @Test
    void addsComment() throws Exception {
        when(items.addComment(eq(5L), eq(8L), any(CommentCreateDto.class)))
                .thenReturn(new CommentDto(9L, "Thanks", "Ada", TIME));

        mvc.perform(asUser(post("/items/{id}/comment", 8)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Thanks\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authorName").value("Ada"));
    }

    @Test
    void createsUser() throws Exception {
        when(users.create(any(UserDto.class))).thenReturn(USER);

        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada\",\"email\":\"ada@example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void updatesUser() throws Exception {
        when(users.update(eq(5L), any(UserDto.class))).thenReturn(USER);

        mvc.perform(patch("/users/{id}", 5).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ada"));
    }

    @Test
    void getsUser() throws Exception {
        when(users.findById(5L)).thenReturn(USER);

        mvc.perform(get("/users/{id}", 5))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ada@example.com"));
    }

    @Test
    void listsUsers() throws Exception {
        when(users.findAll()).thenReturn(List.of(USER));

        mvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5));
    }

    @Test
    void deletesUser() throws Exception {
        mvc.perform(delete("/users/{id}", 5)).andExpect(status().isNoContent());
        verify(users).delete(5L);
    }

    @Test
    void createsBooking() throws Exception {
        when(bookings.create(eq(5L), any(BookingCreateDto.class))).thenReturn(booking(BookingStatus.WAITING));

        mvc.perform(asUser(post("/bookings")).contentType(MediaType.APPLICATION_JSON).content("{\"itemId\":8,\"start\":\"2035-01-02T13:30:00\",\"end\":\"2035-01-02T14:30:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WAITING"));
    }

    @Test
    void approvesBooking() throws Exception {
        when(bookings.decide(5L, 31L, true)).thenReturn(booking(BookingStatus.APPROVED));

        mvc.perform(asUser(patch("/bookings/{id}", 31)).param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void getsBooking() throws Exception {
        when(bookings.findById(5L, 31L)).thenReturn(booking(BookingStatus.APPROVED));

        mvc.perform(asUser(get("/bookings/{id}", 31)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.booker.id").value(5));
    }

    @Test
    void listsBookings() throws Exception {
        when(bookings.findByBooker(5L, BookingState.ALL)).thenReturn(List.of(booking(BookingStatus.APPROVED)));

        mvc.perform(asUser(get("/bookings")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].item.id").value(8));
    }

    @Test
    void listsOwnerBookings() throws Exception {
        when(bookings.findByOwner(5L, BookingState.WAITING)).thenReturn(List.of(booking(BookingStatus.WAITING)));

        mvc.perform(asUser(get("/bookings/owner")).param("state", "WAITING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("WAITING"));
    }

    @Test
    void returnsMissingRequestError() throws Exception {
        when(requests.findById(5L, 99L)).thenThrow(new NotFoundException("Item request was not found"));

        mvc.perform(asUser(get("/requests/{id}", 99)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Item request was not found"));
    }

    @Test
    void rejectsCommentWithoutBooking() throws Exception {
        when(items.addComment(eq(5L), eq(8L), any(CommentCreateDto.class)))
                .thenThrow(new BadRequestException("Booking required"));

        mvc.perform(asUser(post("/items/{id}/comment", 8)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Thanks\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Booking required"));
    }

    @Test
    void forbidsApprovalByNonOwner() throws Exception {
        when(bookings.decide(5L, 31L, true)).thenThrow(new ForbiddenException("Only the owner can decide"));

        mvc.perform(asUser(patch("/bookings/{id}", 31)).param("approved", "true"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Only the owner can decide"));
    }

    @Test
    void rejectsDuplicateEmail() throws Exception {
        when(users.create(any(UserDto.class))).thenThrow(new DuplicateEmailException());

        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Ada\",\"email\":\"ada@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").isString());
    }

    private MockHttpServletRequestBuilder asUser(MockHttpServletRequestBuilder request) {
        return request.header(USER_HEADER, 5L);
    }

    private BookingDto booking(BookingStatus status) {
        return new BookingDto(31L, TIME, TIME.plusHours(1),
                new BookingDto.ItemDto(8L, "Drill"), new BookingDto.BookerDto(5L), status);
    }
}
