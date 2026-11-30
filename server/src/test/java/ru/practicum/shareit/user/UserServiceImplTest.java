package ru.practicum.shareit.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).name("Иван").email("ivan@mail.ru").build();
    }

    @Test
    void createShouldSaveUserWithGeneratedId() {
        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        UserDto result = userService.create(new UserDto(null, "Иван", "ivan@mail.ru"));

        assertEquals(1L, result.getId());
        assertEquals("Иван", result.getName());
        assertEquals("ivan@mail.ru", result.getEmail());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createShouldRejectDuplicateEmail() {
        when(userRepository.existsByEmail("ivan@mail.ru")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> userService.create(new UserDto(null, "Иван", "ivan@mail.ru")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserDto result = userService.update(1L, new UserDto(null, "Пётр", null));

        assertEquals("Пётр", result.getName());
        assertEquals("ivan@mail.ru", result.getEmail());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void updateShouldRejectEmailUsedByAnotherUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("petr@mail.ru", 1L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> userService.update(1L, new UserDto(null, null, "petr@mail.ru")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void updateShouldThrowWhenUserDoesNotExist() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> userService.update(404L, new UserDto(null, "Пётр", null)));
        verify(userRepository, never()).save(any());
    }

    @Test
    void getByIdShouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("ivan@mail.ru", userService.getById(1L).getEmail());
    }

    @Test
    void getByIdShouldThrowWhenUserDoesNotExist() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> userService.getById(404L));
    }

    @Test
    void getAllShouldReturnMappedUsers() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<UserDto> result = userService.getAll();

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void deleteShouldRemoveExistingUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void deleteShouldThrowWhenUserDoesNotExist() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> userService.delete(404L));
        verify(userRepository, never()).deleteById(404L);
    }

    @Test
    void getUserOrThrowShouldReturnEntity() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Иван", userService.getUserOrThrow(1L).getName());
    }

    @Test
    void getUserOrThrowShouldThrowWhenUserIsAbsent() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> userService.getUserOrThrow(404L));

        assertTrue(exception.getMessage().contains("404"));
        verify(userRepository, never()).save(any());
    }
}
