package ru.practicum.shareit.request;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestItemDto;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ItemRequestDtoJsonTest {

    @Autowired
    private JacksonTester<ItemRequestDto> json;

    @Test
    void shouldSerializeCreationDateInIsoFormat() throws IOException {
        ItemRequestDto dto = ItemRequestDto.builder()
                .id(5L)
                .description("Нужна дрель")
                .created(LocalDateTime.of(2030, 1, 1, 10, 0))
                .items(List.of(ItemRequestItemDto.builder()
                        .id(10L)
                        .name("Дрель")
                        .ownerId(2L)
                        .build()))
                .build();

        assertThat(json.write(dto)).isEqualTo("{\"id\":5,\"description\":\"Нужна дрель\","
                + "\"created\":\"2030-01-01T10:00:00\","
                + "\"items\":[{\"id\":10,\"name\":\"Дрель\",\"ownerId\":2}]}");
    }

    @Test
    void shouldDeserializeCreationDate() throws IOException {
        ItemRequestDto dto = json.parse("{\"id\":5,\"description\":\"Нужна дрель\","
                + "\"created\":\"2030-01-01T10:00:00\",\"items\":[]}").getObject();

        assertThat(dto.getCreated()).isEqualTo(LocalDateTime.of(2030, 1, 1, 10, 0));
        assertThat(dto.getItems()).isEmpty();
    }

    @Test
    void shouldSerializeEmptyItemsList() throws IOException {
        ItemRequestDto dto = ItemRequestDto.builder()
                .id(5L)
                .description("Нужна дрель")
                .created(LocalDateTime.of(2030, 1, 1, 10, 0))
                .items(List.of())
                .build();

        assertThat(json.write(dto)).extractingJsonPathArrayValue("$.items").isEmpty();
    }
}
