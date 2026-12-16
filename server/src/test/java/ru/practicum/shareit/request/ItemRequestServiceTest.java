package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemRequestServiceTest {
    @Mock
    private ItemRequestRepository requests;
    @Mock
    private UserRepository users;
    @Mock
    private ItemRepository items;
    @InjectMocks
    private ItemRequestServiceImpl service;

    @Test
    void createsRequestWithTimeAndNoAnswers() {
        User user = new User(1L, "Ada", "ada@example.com");
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(requests.save(any(ItemRequest.class))).thenAnswer(invocation -> {
            ItemRequest request = invocation.getArgument(0);
            assertThat(request.getRequestor()).isSameAs(user);
            request.setId(10L);
            return request;
        });

        ItemRequestDto result = service.create(1L, new ItemRequestCreateDto("A drill"));

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getDescription()).isEqualTo("A drill");
        assertThat(result.getCreated()).isNotNull();
        assertThat(result.getItems()).isEmpty();
        verifyNoInteractions(items);
    }

    @Test
    void doesNotCreateRequestForUnknownUser() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(99L, new ItemRequestCreateDto("A drill")))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(requests, items);
    }

    @Test
    void returnsEmptyListWithoutLookingUpAnswers() {
        when(users.existsById(1L)).thenReturn(true);
        when(requests.findByRequestor_IdOrderByCreatedDescIdDesc(1L)).thenReturn(List.of());

        assertThat(service.findOwn(1L)).isEmpty();
        verifyNoInteractions(items);
    }

    @Test
    void groupsAnswersByRequestAndKeepsRequestOrdering() {
        ItemRequest newer = request(30L, "A saw");
        ItemRequest older = request(20L, "A drill");
        when(users.existsById(1L)).thenReturn(true);
        when(requests.findByRequestor_IdOrderByCreatedDescIdDesc(1L)).thenReturn(List.of(newer, older));
        ItemRepository.RequestAnswer answer = mock(ItemRepository.RequestAnswer.class);
        when(answer.getRequestId()).thenReturn(20L);
        when(answer.getId()).thenReturn(8L);
        when(answer.getName()).thenReturn("Electric drill");
        when(answer.getOwnerId()).thenReturn(5L);
        when(items.findRequestAnswers(List.of(30L, 20L))).thenReturn(List.of(answer));

        List<ItemRequestDto> results = service.findOwn(1L);

        assertThat(results).extracting(ItemRequestDto::getId).containsExactly(30L, 20L);
        assertThat(results.getFirst().getItems()).isEmpty();
        assertThat(results.getLast().getItems()).containsExactly(new ItemRequestDto.Answer(8L, "Electric drill", 5L));
    }

    @Test
    void rejectsUnknownUserAndUnknownRequest() {
        when(users.existsById(99L)).thenReturn(false);

        when(users.existsById(1L)).thenReturn(true);
        when(requests.findById(23L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findOthers(99L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.findById(1L, 23L)).isInstanceOf(NotFoundException.class);
        verifyNoInteractions(items);
    }

    private ItemRequest request(long id, String description) {
        ItemRequest request = new ItemRequest();
        request.setId(id);
        request.setDescription(description);
        request.setCreated(LocalDateTime.now());
        return request;
    }
}
