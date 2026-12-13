package ru.practicum.shareit.item;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.exception.BadRequestException;
import ru.practicum.shareit.exception.BlankFieldException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentCreateDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto;
import ru.practicum.shareit.item.dto.ItemDetailsDto.BookingDates;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final Validator validator;

    @Override
    @Transactional
    public ItemDto create(long ownerId, ItemDto dto) {
        validate(dto);
        User owner = findUser(ownerId);
        Item saved = repository.save(ItemMapper.toItem(dto, owner));
        log.info("Created item {} for user {}", saved.getId(), ownerId);
        return ItemMapper.toItemDto(saved);
    }

    @Override
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public ItemDto update(long ownerId, long itemId, ItemDto dto) {
        findUser(ownerId);
        Item item = findItem(itemId);
        if (item.getOwner().getId() != ownerId) {
            throw itemNotFound(itemId);
        }

        String name = dto.getName();
        if (name != null) {
            if (name.isBlank()) {
                throw new BlankFieldException("name");
            }
            item.setName(name);
        }
        String description = dto.getDescription();
        if (description != null) {
            if (description.isBlank()) {
                throw new BlankFieldException("description");
            }
            item.setDescription(description);
        }
        if (dto.getAvailable() != null) {
            item.setAvailable(dto.getAvailable());
        }

        ItemDto result = ItemMapper.toItemDto(item);
        validate(result);
        log.info("Updated item {} for user {}", itemId, ownerId);
        return result;
    }

    @Override
    public ItemDetailsDto findById(long itemId) {
        Item item = findItem(itemId);
        List<CommentDto> itemComments = comments.findByItemIds(List.of(itemId)).stream()
                .map(ItemMapper::toCommentDto)
                .toList();
        return new ItemDetailsDto(ItemMapper.toItemDto(item), itemComments);
    }

    @Override
    public List<ItemDetailsDto> findByOwner(long ownerId) {
        findUser(ownerId);
        List<Item> ownedItems = repository.findByOwner_IdOrderById(ownerId);
        if (ownedItems.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = ownedItems.stream().map(Item::getId).toList();
        Map<Long, List<CommentDto>> commentsByItem = findComments(itemIds);
        Map<Long, BookingDates> lastBookings = new HashMap<>();
        Map<Long, BookingDates> nextBookings = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (Booking booking : bookings.findNearestApprovedBookings(itemIds, now)) {
            long itemId = booking.getItem().getId();
            BookingDates dates = new BookingDates(booking.getId(), booking.getBooker().getId(),
                    booking.getStart(), booking.getEnd());
            if (booking.getStart().isAfter(now)) {
                nextBookings.put(itemId, dates);
            } else {
                lastBookings.putIfAbsent(itemId, dates);
            }
        }
        return ownedItems.stream()
                .map(item -> new ItemDetailsDto(ItemMapper.toItemDto(item),
                        commentsByItem.getOrDefault(item.getId(), List.of()),
                        lastBookings.get(item.getId()), nextBookings.get(item.getId())))
                .toList();
    }

    @Override
    public List<ItemDto> search(String text) {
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

        Comment comment = new Comment();
        comment.setText(dto.getText());
        comment.setItem(item);
        comment.setAuthor(author);
        comment.setCreated(now);
        return ItemMapper.toCommentDto(comments.save(comment));
    }

    private Map<Long, List<CommentDto>> findComments(Collection<Long> itemIds) {
        return comments.findByItemIds(itemIds).stream()
                .collect(Collectors.groupingBy(comment -> comment.getItem().getId(),
                        Collectors.mapping(ItemMapper::toCommentDto, Collectors.toList())));
    }

    private void validate(ItemDto dto) {
        Set<ConstraintViolation<ItemDto>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        if (dto.getName().length() > 255) {
            throw new BadRequestException("Item name must be at most 255 characters");
        }
    }

    private Item findItem(long itemId) {
        return repository.findById(itemId).orElseThrow(() -> itemNotFound(itemId));
    }

    private User findUser(long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found"));
    }

    private NotFoundException itemNotFound(long itemId) {
        return new NotFoundException("Item " + itemId + " was not found");
    }
}
