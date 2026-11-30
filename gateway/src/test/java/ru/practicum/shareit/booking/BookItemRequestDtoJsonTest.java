package ru.practicum.shareit.booking;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;

import java.io.IOException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JsonTest
class BookItemRequestDtoJsonTest {

    private static ValidatorFactory factory;

    @Autowired
    private JacksonTester<BookItemRequestDto> json;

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
    void shouldDeserializeDatesInIsoFormat() throws IOException {
        String content = "{\"itemId\":10,\"start\":\"2030-01-01T10:00:00\",\"end\":\"2030-01-02T11:30:00\"}";

        BookItemRequestDto dto = json.parse(content).getObject();

        assertEquals(10L, dto.getItemId());
        assertEquals(LocalDateTime.of(2030, 1, 1, 10, 0), dto.getStart());
        assertEquals(LocalDateTime.of(2030, 1, 2, 11, 30), dto.getEnd());
    }

    @Test
    void shouldSerializeDatesInIsoFormat() throws IOException {
        BookItemRequestDto dto = new BookItemRequestDto(10L,
                LocalDateTime.of(2030, 1, 1, 10, 0),
                LocalDateTime.of(2030, 1, 2, 11, 30));

        assertThat(json.write(dto)).isEqualTo("{\"itemId\":10,\"start\":\"2030-01-01T10:00:00\","
                + "\"end\":\"2030-01-02T11:30:00\"}");
    }

    @Test
    void shouldAcceptValidBookingRequest() {
        BookItemRequestDto dto = new BookItemRequestDto(10L,
                LocalDateTime.now().plusDays(1).withNano(0),
                LocalDateTime.now().plusDays(2).withNano(0));

        assertTrue(validator.validate(dto).isEmpty());
    }

    @Test
    void shouldRejectRequestWithoutItemId() {
        BookItemRequestDto dto = new BookItemRequestDto(null,
                LocalDateTime.now().plusDays(1).withNano(0),
                LocalDateTime.now().plusDays(2).withNano(0));

        assertFalse(validator.validate(dto).isEmpty());
    }

    @Test
    void shouldRejectRequestWithNonPositiveItemId() {
        BookItemRequestDto dto = new BookItemRequestDto(-1L,
                LocalDateTime.now().plusDays(1).withNano(0),
                LocalDateTime.now().plusDays(2).withNano(0));

        assertFalse(validator.validate(dto).isEmpty());
    }

    @Test
    void shouldRejectRequestWithoutDates() {
        BookItemRequestDto dto = new BookItemRequestDto(10L, null, null);

        assertFalse(validator.validate(dto).isEmpty());
    }

    @Test
    void shouldRejectRequestWithPastEnd() {
        BookItemRequestDto dto = new BookItemRequestDto(10L,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().minusDays(1));

        assertFalse(validator.validate(dto).isEmpty());
    }
}
