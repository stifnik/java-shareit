package ru.practicum.shareit.user;

import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

public interface UserService {
    UserDto create(UserDto dto);

    UserDto update(long userId, UserDto dto);

    UserDto findById(long userId);

    List<UserDto> findAll();

    void delete(long userId);
}
