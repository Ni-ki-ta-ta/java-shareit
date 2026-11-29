package ru.practicum.shareit.item;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class CommentDtoJsonTest {

    @Autowired
    private JacksonTester<CommentDto> commentJson;

    @Autowired
    private JacksonTester<ItemWithBookingsDto> itemJson;

    @Test
    void shouldSerializeCreationDateInIsoFormat() throws IOException {
        CommentDto dto = CommentDto.builder()
                .id(50L)
                .text("Отличная дрель")
                .authorName("Пётр")
                .created(LocalDateTime.of(2030, 1, 1, 10, 0))
                .build();

        assertThat(commentJson.write(dto)).isEqualTo("{\"id\":50,\"text\":\"Отличная дрель\","
                + "\"authorName\":\"Пётр\",\"created\":\"2030-01-01T10:00:00\"}");
    }

    @Test
    void shouldDeserializeCreationDate() throws IOException {
        CommentDto dto = commentJson.parse("{\"id\":50,\"text\":\"Отличная дрель\","
                + "\"authorName\":\"Пётр\",\"created\":\"2030-01-01T10:00:00\"}").getObject();

        assertThat(dto.getCreated()).isEqualTo(LocalDateTime.of(2030, 1, 1, 10, 0));
    }

    @Test
    void shouldKeepNullableBookingFieldsInItemResponse() throws IOException {
        ItemWithBookingsDto dto = new ItemWithBookingsDto(ItemDto.builder()
                .id(10L)
                .name("Дрель")
                .description("Мощная")
                .available(true)
                .build());
        dto.setComments(List.of());

        assertThat(itemJson.write(dto)).isEqualTo("{\"id\":10,\"name\":\"Дрель\","
                + "\"description\":\"Мощная\",\"available\":true,\"requestId\":null,"
                + "\"comments\":[],\"lastBooking\":null,\"nextBooking\":null}");
    }
}
