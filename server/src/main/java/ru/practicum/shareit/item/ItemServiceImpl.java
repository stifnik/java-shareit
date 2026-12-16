package ru.practicum.shareit.item;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemServiceImpl implements ItemService {
    private final ItemRepository repository;
    private final UserRepository users;
    private final BookingRepository bookings;
    private final CommentRepository comments;
    private final ItemRequestRepository requests;

    @Override
    @Transactional
    public ItemDto create(long ownerId, ItemDto dto) {
        User owner = findUser(ownerId);
        Long requestId = dto.getRequestId();
        ItemRequest request = requestId == null ? null : requests.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Item request " + requestId + " was not found"));
        Item saved = repository.save(ItemMapper.toItem(dto, owner, request));
        log.info("Created item {} for user {}", saved.getId(), ownerId);
        return ItemMapper.toItemDto(saved);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ItemDto update(long ownerId, long itemId, ItemDto dto) {
        requireUserExists(ownerId);
        Item item = findItem(itemId);
        if (item.getOwner().getId() != ownerId) {
            throw itemNotFound(itemId);
        }

        if (dto.getName() != null) {
            item.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            item.setDescription(dto.getDescription());
        }
        if (dto.getAvailable() != null) {
            item.setAvailable(dto.getAvailable());
        }

        ItemDto result = ItemMapper.toItemDto(item);
        log.info("Updated item {} for user {}", itemId, ownerId);
        return result;
    }

    @Override
    public ItemDetailsDto findById(long userId, long itemId) {
        requireUserExists(userId);
        Item item = findItem(itemId);
        if (item.getOwner().getId() == userId) {
            return getOwnerItemDetails(List.of(item)).getFirst();
        }
        List<CommentDto> itemComments = comments.findByItemIds(List.of(itemId)).stream()
                .map(CommentMapper::toCommentDto)
                .toList();
        return ItemMapper.toItemDetailsDto(item, itemComments, null, null);
    }

    @Override
    public List<ItemDetailsDto> findByOwner(long ownerId) {
        requireUserExists(ownerId);
        return getOwnerItemDetails(repository.findByOwner_IdOrderById(ownerId));
    }

    private List<ItemDetailsDto> getOwnerItemDetails(List<Item> ownedItems) {
        if (ownedItems.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = ownedItems.stream().map(Item::getId).toList();
        Map<Long, List<CommentDto>> commentsByItem = findComments(itemIds);
        Map<Long, Booking> lastBookings = new HashMap<>();
        Map<Long, Booking> nextBookings = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (Booking booking : bookings.findNearestApprovedBookings(itemIds, now)) {
            long itemId = booking.getItem().getId();
            if (booking.getStart().isAfter(now)) {
                nextBookings.put(itemId, booking);
            } else {
                lastBookings.putIfAbsent(itemId, booking);
            }
        }
        return ownedItems.stream()
                .map(item -> ItemMapper.toItemDetailsDto(item,
                        commentsByItem.getOrDefault(item.getId(), List.of()),
                        lastBookings.get(item.getId()), nextBookings.get(item.getId())))
                .toList();
    }

    @Override
    public List<ItemDto> search(long userId, String text) {
        requireUserExists(userId);
        if (text.isBlank()) {
            return List.of();
        }
        String pattern = "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        return repository.findAvailableByText(pattern).stream().map(ItemMapper::toItemDto).toList();
    }

    @Override
    @Transactional
    public CommentDto addComment(long authorId, long itemId, CommentCreateDto dto) {
        Item item = findItem(itemId);
        User author = findUser(authorId);
        LocalDateTime now = LocalDateTime.now();
        if (!bookings.existsByItem_IdAndBooker_IdAndStatusAndEndLessThanEqual(
                itemId, authorId, BookingStatus.APPROVED, now)) {
            throw new BadRequestException("Only a user who has completed a booking for this item can comment");
        }

        Comment comment = CommentMapper.toComment(dto, item, author, now);
        return CommentMapper.toCommentDto(comments.save(comment));
    }

    private Map<Long, List<CommentDto>> findComments(Collection<Long> itemIds) {
        return comments.findByItemIds(itemIds).stream()
                .collect(Collectors.groupingBy(comment -> comment.getItem().getId(),
                        Collectors.mapping(CommentMapper::toCommentDto, Collectors.toList())));
    }

    private Item findItem(long itemId) {
        return repository.findById(itemId).orElseThrow(() -> itemNotFound(itemId));
    }

    private User findUser(long userId) {
        return users.findById(userId)
                .orElseThrow(() -> userNotFound(userId));
    }

    private void requireUserExists(long userId) {
        if (!users.existsById(userId)) {
            throw userNotFound(userId);
        }
    }

    private NotFoundException userNotFound(long userId) {
        return new NotFoundException("User " + userId + " was not found");
    }

    private NotFoundException itemNotFound(long itemId) {
        return new NotFoundException("Item " + itemId + " was not found");
    }
}
