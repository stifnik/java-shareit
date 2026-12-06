package ru.practicum.shareit.user;

public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException() {
        super("Email address is already in use");
    }
}
