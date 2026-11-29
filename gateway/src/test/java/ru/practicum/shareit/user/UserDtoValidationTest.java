package ru.practicum.shareit.user;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.shareit.user.dto.UpdateUserDto;
import ru.practicum.shareit.user.dto.UserDto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserDtoValidationTest {

    private static ValidatorFactory factory;
    private Validator validator;

    @BeforeAll
    static void createValidatorFactory() {
        factory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void closeValidatorFactory() {
        factory.close();
    }

    @BeforeEach
    void setUp() {
        validator = factory.getValidator();
    }

    @Test
    void shouldRejectUserWithoutName() {
        assertFalse(validator.validate(new UserDto(null, null, "ivan@mail.ru")).isEmpty());
    }

    @Test
    void shouldRejectUserWithBlankName() {
        assertFalse(validator.validate(new UserDto(null, "   ", "ivan@mail.ru")).isEmpty());
    }

    @Test
    void shouldRejectUserWithTooLongName() {
        assertFalse(validator.validate(new UserDto(null, "a".repeat(256), "ivan@mail.ru")).isEmpty());
    }

    @Test
    void shouldRejectUserWithoutEmail() {
        assertFalse(validator.validate(new UserDto(null, "Иван", null)).isEmpty());
    }

    @Test
    void shouldRejectUserWithBlankEmail() {
        assertFalse(validator.validate(new UserDto(null, "Иван", "  ")).isEmpty());
    }

    @Test
    void shouldRejectUserWithInvalidEmail() {
        assertFalse(validator.validate(new UserDto(null, "Иван", "user.com")).isEmpty());
    }

    @Test
    void shouldRejectUserWithTooLongEmail() {
        String email = "a".repeat(500) + "@mail.ru";

        assertFalse(validator.validate(new UserDto(null, "Иван", email)).isEmpty());
    }

    @Test
    void shouldAcceptValidUser() {
        assertTrue(validator.validate(new UserDto(null, "Иван", "ivan@mail.ru")).isEmpty());
    }

    @Test
    void shouldAcceptEmptyUpdateRequest() {
        assertTrue(validator.validate(new UpdateUserDto(null, null)).isEmpty());
    }

    @Test
    void shouldAcceptPartialUpdateRequest() {
        assertTrue(validator.validate(new UpdateUserDto("Пётр", null)).isEmpty());
        assertTrue(validator.validate(new UpdateUserDto(null, "petr@mail.ru")).isEmpty());
    }

    @Test
    void shouldRejectUpdateWithBlankName() {
        assertFalse(validator.validate(new UpdateUserDto("  ", null)).isEmpty());
    }

    @Test
    void shouldRejectUpdateWithInvalidEmail() {
        assertFalse(validator.validate(new UpdateUserDto(null, "broken")).isEmpty());
    }
}
