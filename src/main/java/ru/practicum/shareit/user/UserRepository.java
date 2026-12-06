package ru.practicum.shareit.user;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    User save(User user);

    void update(User user);

    Optional<User> findById(long userId);

    Optional<User> findByEmail(String email);

    List<User> findAll();

    void deleteById(long userId);
}
