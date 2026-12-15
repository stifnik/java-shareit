package ru.practicum.shareit.user;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {
    private final UserRepository repository;
    private final Validator validator;

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UserDto create(UserDto dto) {
        requireUniqueEmail(dto.getEmail(), null);
        User saved = repository.save(UserMapper.toUser(dto));
        log.info("Created user {}", saved.getId());
        return UserMapper.toUserDto(saved);
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public UserDto update(long userId, UserDto dto) {
        User user = findUser(userId);
        UserDto result = UserMapper.toUpdatedUserDto(user, dto);
        validate(result);
        String email = result.getEmail();
        if (!user.getEmail().equals(email)) {
            requireUniqueEmail(email, userId);
            user.setEmail(email);
        }
        user.setName(result.getName());
        log.info("Updated user {}", userId);
        return result;
    }

    @Override
    public UserDto findById(long userId) {
        return UserMapper.toUserDto(findUser(userId));
    }

    @Override
    public List<UserDto> findAll() {
        return repository.findAll(Sort.by("id")).stream().map(UserMapper::toUserDto).toList();
    }

    @Override
    @Transactional
    public void delete(long userId) {
        repository.delete(findUser(userId));
        log.info("Deleted user {} and their items", userId);
    }

    private void requireUniqueEmail(String email, Long userId) {
        Optional<User> existing = repository.findByEmailIgnoreCase(email);
        if (existing.isPresent() && !existing.get().getId().equals(userId)) {
            throw new DuplicateEmailException();
        }
    }

    private void validate(UserDto dto) {
        Set<ConstraintViolation<UserDto>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private User findUser(long userId) {
        return repository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User " + userId + " was not found"));
    }
}
