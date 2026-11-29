package ru.practicum.shareit.request;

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
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JsonTest
class ItemRequestCreateDtoJsonTest {

    private static ValidatorFactory factory;

    @Autowired
    private JacksonTester<ItemRequestCreateDto> json;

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
    void shouldDeserializeDescription() throws IOException {
        ItemRequestCreateDto dto = json.parse("{\"description\":\"Нужна дрель\"}").getObject();

        assertEquals("Нужна дрель", dto.getDescription());
    }

    @Test
    void shouldSerializeDescription() throws IOException {
        assertThat(json.write(new ItemRequestCreateDto("Нужна дрель")))
                .isEqualTo("{\"description\":\"Нужна дрель\"}");
    }

    @Test
    void shouldAcceptValidRequest() {
        assertTrue(validator.validate(new ItemRequestCreateDto("Нужна дрель")).isEmpty());
    }

    @Test
    void shouldRejectRequestWithoutDescription() {
        assertFalse(validator.validate(new ItemRequestCreateDto(null)).isEmpty());
    }

    @Test
    void shouldRejectRequestWithBlankDescription() {
        assertFalse(validator.validate(new ItemRequestCreateDto("   ")).isEmpty());
    }

    @Test
    void shouldRejectTooLongDescription() {
        assertFalse(validator.validate(new ItemRequestCreateDto("a".repeat(1025))).isEmpty());
    }
}
