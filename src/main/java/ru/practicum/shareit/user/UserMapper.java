package ru.practicum.shareit.user;

import ru.practicum.shareit.user.dto.UserDto;

public final class UserMapper {
    private UserMapper() {
    }

    public static UserDto toUserDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }

    public static User toUser(UserDto dto) {
        return new User(null, dto.getName(), dto.getEmail());
    }

    public static UserDto toUpdatedUserDto(User user, UserDto changes) {
        String name = changes.getName() == null ? user.getName() : changes.getName();
        String email = changes.getEmail() == null ? user.getEmail() : changes.getEmail();
        return new UserDto(user.getId(), name, email);
    }
}
