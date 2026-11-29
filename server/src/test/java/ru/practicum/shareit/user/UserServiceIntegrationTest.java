package ru.practicum.shareit.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Test
    void createShouldPersistUser() {
        UserDto created = userService.create(new UserDto(null, "Иван", uniqueEmail()));

        assertNotNull(created.getId());
        assertEquals(1, userRepository.findById(created.getId()).stream().count());
    }

    @Test
    void createShouldRejectDuplicateEmail() {
        String email = uniqueEmail();
        userService.create(new UserDto(null, "Иван", email));

        assertThrows(ConflictException.class,
                () -> userService.create(new UserDto(null, "Пётр", email)));
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        String email = uniqueEmail();
        UserDto created = userService.create(new UserDto(null, "Иван", email));

        UserDto updated = userService.update(created.getId(), new UserDto(null, "Пётр", null));

        assertEquals("Пётр", updated.getName());
        assertEquals(email, updated.getEmail());
    }

    @Test
    void updateShouldRejectEmailOfAnotherUser() {
        String email = uniqueEmail();
        userService.create(new UserDto(null, "Иван", email));
        UserDto second = userService.create(new UserDto(null, "Пётр", uniqueEmail()));

        assertThrows(ConflictException.class,
                () -> userService.update(second.getId(), new UserDto(null, null, email)));
    }

    @Test
    void getAndDeleteShouldWorkThroughDatabase() {
        UserDto created = userService.create(new UserDto(null, "Иван", uniqueEmail()));

        assertEquals("Иван", userService.getById(created.getId()).getName());
        assertEquals(1, userService.getAll().stream()
                .filter(user -> user.getId().equals(created.getId()))
                .count());

        userService.delete(created.getId());

        assertThrows(NotFoundException.class, () -> userService.getById(created.getId()));
    }

    @Test
    void getByIdShouldThrowForUnknownUser() {
        assertThrows(NotFoundException.class, () -> userService.getById(999_999L));
    }

    private String uniqueEmail() {
        return UUID.randomUUID().toString().replace("-", "") + "@example.org";
    }
}
