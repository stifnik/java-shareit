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

    public static User updateUserFields(User user, UserDto changes) {
        User updated = new User(user.getId(), user.getName(), user.getEmail());
        if (changes.getName() != null) {
            updated.setName(changes.getName());
        }
        if (changes.getEmail() != null) {
            updated.setEmail(changes.getEmail());
        }
        return updated;
    }
}
