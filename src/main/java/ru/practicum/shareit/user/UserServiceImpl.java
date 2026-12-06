package ru.practicum.shareit.user;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository repository;
    private final ItemRepository itemRepository;
    private final Validator validator;

    @Override
    public UserDto create(UserDto dto) {
        User user = UserMapper.toUser(dto);
        requireUniqueEmail(user);
        User saved = repository.save(user);
        log.info("Created user {}", saved.getId());
        return UserMapper.toUserDto(saved);
    }

    @Override
    public UserDto update(long userId, UserDto dto) {
        User current = findUser(userId);
        User updated = UserMapper.updateUserFields(current, dto);
        UserDto result = UserMapper.toUserDto(updated);
        Set<ConstraintViolation<UserDto>> violations = validator.validate(result);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        requireUniqueEmail(updated);
        repository.update(updated);
        log.info("Updated user {}", userId);
        return result;
    }

    @Override
    public UserDto findById(long userId) {
        return UserMapper.toUserDto(findUser(userId));
    }

    @Override
    public List<UserDto> findAll() {
        return repository.findAll().stream().map(UserMapper::toUserDto).toList();
    }

    @Override
    public void delete(long userId) {
        findUser(userId);
        itemRepository.deleteByOwnerId(userId);
        repository.deleteById(userId);
        log.info("Deleted user {} and their items", userId);
    }

    private void requireUniqueEmail(User user) {
        Optional<User> existing = repository.findByEmail(user.getEmail());
        if (existing.isPresent() && !existing.get().getId().equals(user.getId())) {
            throw new DuplicateEmailException();
        }
    }

    private User findUser(long userId) {
        return repository.findById(userId).orElseThrow(() -> userNotFound(userId));
    }

    private NotFoundException userNotFound(long userId) {
        return new NotFoundException("User " + userId + " was not found");
    }
}
