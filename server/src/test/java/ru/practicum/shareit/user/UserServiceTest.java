package ru.practicum.shareit.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository repository;
    @InjectMocks
    private UserServiceImpl service;

    private final User user = new User(1L, "Ada", "ada@example.com");

    @Test
    void createsUserWithGeneratedId() {
        UserDto input = new UserDto(null, "Ada", "ada@example.com");
        when(repository.findByEmailIgnoreCase(input.getEmail())).thenReturn(Optional.empty());
        when(repository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        UserDto result = service.create(input);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getName()).isEqualTo(input.getName());
        assertThat(result.getEmail()).isEqualTo(input.getEmail());
    }

    @Test
    void doesNotSaveUserWithDuplicateEmail() {
        UserDto input = new UserDto(null, "Bob", "ADA@example.com");
        when(repository.findByEmailIgnoreCase(input.getEmail())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.create(input)).isInstanceOf(DuplicateEmailException.class);
        verify(repository, never()).save(any(User.class));
    }

    @Test
    void changesNameWithoutCheckingUnchangedEmail() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        UserDto result = service.update(1L, new UserDto(null, "Ada L", null));

        assertThat(user.getName()).isEqualTo("Ada L");
        assertThat(result.getEmail()).isEqualTo("ada@example.com");
        verify(repository, never()).findByEmailIgnoreCase(any());
    }

    @Test
    void allowsChangingCaseOfOwnEmail() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.findByEmailIgnoreCase("ADA@example.com")).thenReturn(Optional.of(user));

        UserDto result = service.update(1L, new UserDto(null, null, "ADA@example.com"));

        assertThat(user.getEmail()).isEqualTo("ADA@example.com");
        assertThat(result.getName()).isEqualTo("Ada");
    }

    @Test
    void keepsExistingDataWhenNewEmailIsTaken() {
        User other = new User(2L, "Bob", "bob@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.findByEmailIgnoreCase(other.getEmail())).thenReturn(Optional.of(other));

        UserDto changes = new UserDto(null, "New name", other.getEmail());
        assertThatThrownBy(() -> service.update(1L, changes)).isInstanceOf(DuplicateEmailException.class);
        assertThat(user.getName()).isEqualTo("Ada");
        assertThat(user.getEmail()).isEqualTo("ada@example.com");
    }

    @Test
    void rejectsUnknownUser() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void listsUsersInIdOrder() {
        User other = new User(2L, "Bob", "bob@example.com");
        when(repository.findAll(Sort.by("id"))).thenReturn(List.of(user, other));

        assertThat(service.findAll()).extracting(UserDto::getId).containsExactly(1L, 2L);
    }

    @Test
    void deletesExistingUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        service.delete(1L);

        verify(repository).delete(user);
    }
}
