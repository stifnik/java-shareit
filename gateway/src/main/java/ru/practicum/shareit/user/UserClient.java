package ru.practicum.shareit.user;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import ru.practicum.shareit.client.BaseClient;
import ru.practicum.shareit.user.dto.UserCreateDto;
import ru.practicum.shareit.user.dto.UserUpdateDto;

@Service
public class UserClient extends BaseClient {
    private static final String API_PREFIX = "/users";

    public UserClient(RestTemplate rest) {
        super(rest);
    }

    public ResponseEntity<Object> create(UserCreateDto dto) {
        return post(API_PREFIX, null, dto);
    }

    public ResponseEntity<Object> update(long userId, UserUpdateDto dto) {
        return patch(API_PREFIX + "/" + userId, null, dto);
    }

    public ResponseEntity<Object> findById(long userId) {
        return get(API_PREFIX + "/" + userId, null);
    }

    public ResponseEntity<Object> findAll() {
        return get(API_PREFIX, null);
    }

    public ResponseEntity<Object> delete(long userId) {
        return delete(API_PREFIX + "/" + userId);
    }
}
