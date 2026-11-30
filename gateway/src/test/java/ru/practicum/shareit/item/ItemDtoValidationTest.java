package ru.practicum.shareit.item;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.UpdateItemDto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemDtoValidationTest {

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
    void shouldRejectItemWithoutName() {
        assertFalse(validator.validate(item(null, "Мощная дрель", true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithBlankName() {
        assertFalse(validator.validate(item("   ", "Мощная дрель", true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithTooLongName() {
        assertFalse(validator.validate(item("a".repeat(256), "Мощная дрель", true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithoutDescription() {
        assertFalse(validator.validate(item("Дрель", null, true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithBlankDescription() {
        assertFalse(validator.validate(item("Дрель", "  ", true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithTooLongDescription() {
        assertFalse(validator.validate(item("Дрель", "a".repeat(1025), true)).isEmpty());
    }

    @Test
    void shouldRejectItemWithoutAvailableFlag() {
        assertFalse(validator.validate(item("Дрель", "Мощная дрель", null)).isEmpty());
    }

    @Test
    void shouldAcceptValidItem() {
        assertTrue(validator.validate(item("Дрель", "Мощная дрель", true)).isEmpty());
    }

    @Test
    void shouldAcceptPositiveRequestId() {
        ItemDto item = ItemDto.builder()
                .name("Дрель")
                .description("Мощная дрель")
                .available(true)
                .requestId(5L)
                .build();

        assertTrue(validator.validate(item).isEmpty());
    }

    @Test
    void shouldRejectNonPositiveRequestId() {
        ItemDto zeroRequestId = ItemDto.builder()
                .name("Дрель")
                .description("Мощная дрель")
                .available(true)
                .requestId(0L)
                .build();

        assertFalse(validator.validate(zeroRequestId).isEmpty());
        assertFalse(validator.validate(new UpdateItemDto(null, null, null, -5L)).isEmpty());
    }

    @Test
    void shouldAcceptEmptyItemUpdate() {
        assertTrue(validator.validate(new UpdateItemDto(null, null, null, null)).isEmpty());
    }

    @Test
    void shouldRejectUpdateWithBlankName() {
        assertFalse(validator.validate(new UpdateItemDto("  ", null, null, null)).isEmpty());
    }

    @Test
    void shouldRejectUpdateWithBlankDescription() {
        assertFalse(validator.validate(new UpdateItemDto(null, "  ", null, null)).isEmpty());
    }

    @Test
    void shouldAcceptValidItemUpdate() {
        assertTrue(validator.validate(
                new UpdateItemDto("Новая дрель", "Ещё мощнее", false, 5L)).isEmpty());
    }

    @Test
    void shouldRejectEmptyComment() {
        assertFalse(validator.validate(new CommentDto("  ")).isEmpty());
    }

    @Test
    void shouldRejectTooLongComment() {
        assertFalse(validator.validate(new CommentDto("a".repeat(2049))).isEmpty());
    }

    @Test
    void shouldAcceptValidComment() {
        assertTrue(validator.validate(new CommentDto("Отличная дрель")).isEmpty());
    }

    private ItemDto item(String name, String description, Boolean available) {
        return ItemDto.builder()
                .name(name)
                .description(description)
                .available(available)
                .build();
    }
}
