package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {
    @Mock
    private ItemRepository items;
    @Mock
    private UserRepository users;
    @Mock
    private BookingRepository bookings;
    @Mock
    private CommentRepository comments;
    @Mock
    private ItemRequestRepository requests;
    @InjectMocks
    private ItemServiceImpl service;

    @Test
    void savesAndReturnsTheLinkToAnExistingRequest() {
        User owner = new User(1L, "Ada", "ada@example.com");
        when(users.findById(1L)).thenReturn(Optional.of(owner));
        ItemRequest request = new ItemRequest();
        request.setId(9L);
        when(requests.findById(9L)).thenReturn(Optional.of(request));
        when(items.save(any(Item.class))).thenAnswer(invocation -> {
            Item item = invocation.getArgument(0);
            assertThat(item.getOwner()).isSameAs(owner);
            assertThat(item.getRequest()).isSameAs(request);
            item.setId(13L);
            return item;
        });

        ItemDto created = service.create(1L, new ItemDto(null, "Drill", "Cordless", true, 9L));

        assertThat(created.getId()).isEqualTo(13L);
        assertThat(created.getRequestId()).isEqualTo(9L);
    }

    @Test
    void doesNotSaveAnItemForAnUnknownRequest() {
        when(users.findById(1L)).thenReturn(Optional.of(new User(1L, "Ada", "ada@example.com")));
        when(requests.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(1L, new ItemDto(null, "Drill", "Cordless", true, 9L)))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(items);
    }
}
