package ru.practicum.shareit.item;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import java.util.List;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class ItemServiceImpl implements ItemService {
    private final ItemRepository repository;
    private final UserRepository users;
    private final Validator validator;

    @Override
    public ItemDto create(long ownerId, ItemDto dto) {
        User owner = findOwner(ownerId);
        Item saved = repository.save(ItemMapper.toItem(dto, owner));
        log.info("Created item {} for user {}", saved.getId(), ownerId);
        return ItemMapper.toItemDto(saved);
    }

    @Override
    public ItemDto update(long ownerId, long itemId, ItemDto dto) {
        findOwner(ownerId);
        Item current = findItem(itemId);
        if (current.getOwner().getId() != ownerId) {
            throw itemNotFound(itemId);
        }
        Item updated = ItemMapper.updateItemFields(current, dto);
        ItemDto result = ItemMapper.toItemDto(updated);
        Set<ConstraintViolation<ItemDto>> violations = validator.validate(result);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        repository.update(updated);
        log.info("Updated item {} for user {}", itemId, ownerId);
        return result;
    }

    @Override
    public ItemDto findById(long itemId) {
        return ItemMapper.toItemDto(findItem(itemId));
    }

    @Override
    public List<ItemDto> findByOwner(long ownerId) {
        findOwner(ownerId);
        return repository.findByOwnerId(ownerId).stream().map(ItemMapper::toItemDto).toList();
    }

    @Override
    public List<ItemDto> search(String text) {
        if (text.isBlank()) {
            return List.of();
        }
        return repository.findAvailableByText(text).stream().map(ItemMapper::toItemDto).toList();
    }

    private Item findItem(long itemId) {
        return repository.findById(itemId).orElseThrow(() -> itemNotFound(itemId));
    }

    private User findOwner(long ownerId) {
        return users.findById(ownerId)
                .orElseThrow(() -> new NotFoundException("User " + ownerId + " was not found"));
    }

    private NotFoundException itemNotFound(long itemId) {
        return new NotFoundException("Item " + itemId + " was not found");
    }
}
