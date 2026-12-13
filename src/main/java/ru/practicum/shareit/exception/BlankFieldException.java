package ru.practicum.shareit.exception;

public class BlankFieldException extends RuntimeException {
    public BlankFieldException(String field) {
        super(field + " must not be blank");
    }
}
