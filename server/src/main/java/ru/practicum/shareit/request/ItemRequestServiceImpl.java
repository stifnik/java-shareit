package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestDto.Answer;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemRequestServiceImpl implements ItemRequestService {
    private final ItemRequestRepository requests;
    private final UserRepository users;
    private final ItemRepository items;

    @Override
    @Transactional
    public ItemRequestDto create(long userId, ItemRequestCreateDto dto) {
        User requestor = users.findById(userId).orElseThrow(() -> userNotFound(userId));
        ItemRequest request = ItemRequestMapper.toItemRequest(dto, requestor, LocalDateTime.now());
        return ItemRequestMapper.toItemRequestDto(requests.save(request), List.of());
    }

    @Override
    public List<ItemRequestDto> findOwn(long userId) {
        requireUserExists(userId);
        return withAnswers(requests.findByRequestor_IdOrderByCreatedDescIdDesc(userId));
    }

    @Override
    public List<ItemRequestDto> findOthers(long userId) {
        requireUserExists(userId);
        return withAnswers(requests.findByRequestor_IdNotOrderByCreatedDescIdDesc(userId));
    }

    @Override
    public ItemRequestDto findById(long userId, long requestId) {
        requireUserExists(userId);
        ItemRequest request = requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Item request " + requestId + " was not found"));
        return withAnswers(List.of(request)).getFirst();
    }

    private List<ItemRequestDto> withAnswers(List<ItemRequest> found) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Long> ids = found.stream().map(ItemRequest::getId).toList();
        Map<Long, List<Answer>> answers = items.findRequestAnswers(ids).stream()
                .collect(Collectors.groupingBy(ItemRepository.RequestAnswer::getRequestId,
                        Collectors.mapping(ItemRequestMapper::toAnswer, Collectors.toList())));
        return found.stream()
                .map(request -> ItemRequestMapper.toItemRequestDto(request,
                        answers.getOrDefault(request.getId(), List.of())))
                .toList();
    }

    private void requireUserExists(long userId) {
        if (!users.existsById(userId)) {
            throw userNotFound(userId);
        }
    }

    private NotFoundException userNotFound(long userId) {
        return new NotFoundException("User " + userId + " was not found");
    }
}
