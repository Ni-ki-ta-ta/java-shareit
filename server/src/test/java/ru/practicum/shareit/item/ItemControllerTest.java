package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemService itemService;

    @Test
    void createShouldReturn201() throws Exception {
        ItemDto response = ItemDto.builder().id(10L).name("Дрель")
                .description("Мощная").available(true).build();
        when(itemService.create(eq(1L), any(ItemDto.class))).thenReturn(response);

        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void createShouldReturn201WithRequestLink() throws Exception {
        ItemDto response = ItemDto.builder().id(10L).name("Дрель")
                .description("Мощная").available(true).requestId(5L).build();
        when(itemService.create(eq(1L), any(ItemDto.class))).thenReturn(response);

        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true,"
                                + "\"requestId\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").value(5));
    }

    @Test
    void createShouldReturn400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void createShouldReturn400WhenServiceRejectsData() throws Exception {
        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenThrow(new IllegalArgumentException("Название вещи не должно быть пустым"));

        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void createShouldReturn404WhenRequestDoesNotExist() throws Exception {
        when(itemService.create(eq(1L), any(ItemDto.class)))
                .thenThrow(new NotFoundException("Запрос с id=404 не найден"));

        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true,"
                                + "\"requestId\":404}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateShouldReturn200() throws Exception {
        ItemDto response = ItemDto.builder().id(10L).name("Новая дрель")
                .description("Мощная").available(true).build();
        when(itemService.update(eq(1L), eq(10L), any(ItemDto.class))).thenReturn(response);

        mockMvc.perform(patch("/items/10")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Новая дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новая дрель"));
    }

    @Test
    void updateShouldReturn404ForNotOwner() throws Exception {
        when(itemService.update(eq(2L), eq(10L), any(ItemDto.class)))
                .thenThrow(new NotFoundException("Изменять вещь может только её владелец"));

        mockMvc.perform(patch("/items/10")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Новая дрель\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByIdShouldReturnItemWithComments() throws Exception {
        ItemWithBookingsDto response = new ItemWithBookingsDto(ItemDto.builder()
                .id(10L).name("Дрель").description("Мощная").available(true).build());
        response.setComments(List.of());
        when(itemService.getById(1L, 10L)).thenReturn(response);

        mockMvc.perform(get("/items/10").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments").isArray())
                .andExpect(jsonPath("$.lastBooking").doesNotExist());

        verify(itemService).getById(1L, 10L);
    }

    @Test
    void getByIdShouldWorkWithoutUserHeader() throws Exception {
        ItemWithBookingsDto response = new ItemWithBookingsDto(ItemDto.builder()
                .id(10L).name("Дрель").description("Мощная").available(true).build());
        response.setComments(List.of());
        when(itemService.getById(null, 10L)).thenReturn(response);

        mockMvc.perform(get("/items/10"))
                .andExpect(status().isOk());

        verify(itemService).getById(null, 10L);
    }

    @Test
    void getByIdShouldReturn404() throws Exception {
        when(itemService.getById(1L, 404L)).thenThrow(new NotFoundException("Вещь с id=404 не найдена"));

        mockMvc.perform(get("/items/404").header(USER_HEADER, 1L))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByOwnerShouldReturnList() throws Exception {
        ItemWithBookingsDto response = new ItemWithBookingsDto(ItemDto.builder()
                .id(10L).name("Дрель").description("Мощная").available(true).build());
        response.setComments(List.of());
        when(itemService.getByOwner(1L, 0, 10)).thenReturn(List.of(response));

        mockMvc.perform(get("/items").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));
    }

    @Test
    void searchShouldReturnList() throws Exception {
        when(itemService.search("дрель", 0, 10)).thenReturn(List.of(
                ItemDto.builder().id(10L).name("Дрель").description("Мощная").available(true).build()));

        mockMvc.perform(get("/items/search").param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Дрель"));
    }

    @Test
    void searchShouldReturn400WhenTextIsMissing() throws Exception {
        mockMvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemService);
    }

    @Test
    void getByOwnerShouldPassPagination() throws Exception {
        when(itemService.getByOwner(1L, 5, 20)).thenReturn(List.of());

        mockMvc.perform(get("/items")
                        .header(USER_HEADER, 1L)
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(itemService).getByOwner(1L, 5, 20);
    }

    @Test
    void searchShouldPassPagination() throws Exception {
        when(itemService.search("дрель", 5, 20)).thenReturn(List.of());

        mockMvc.perform(get("/items/search")
                        .param("text", "дрель")
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(itemService).search("дрель", 5, 20);
    }

    @Test
    void getByOwnerShouldReturn400ForInvalidPagination() throws Exception {
        when(itemService.getByOwner(1L, -1, 10))
                .thenThrow(new IllegalArgumentException("Параметры пагинации заданы некорректно"));

        mockMvc.perform(get("/items")
                        .header(USER_HEADER, 1L)
                        .param("from", "-1"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addCommentShouldReturn201() throws Exception {
        CommentDto response = CommentDto.builder().id(50L).text("Отлично")
                .authorName("Пётр").created(LocalDateTime.now()).build();
        when(itemService.addComment(2L, 10L, "Отлично")).thenReturn(response);

        mockMvc.perform(post("/items/10/comment")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Отлично\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Пётр"))
                .andExpect(jsonPath("$.created").exists());
    }

    @Test
    void addCommentShouldReturn400WhenBookingIsNotCompleted() throws Exception {
        when(itemService.addComment(2L, 10L, "Отлично"))
                .thenThrow(new IllegalArgumentException(
                        "Оставить отзыв можно только после завершённого бронирования"));

        mockMvc.perform(post("/items/10/comment")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Отлично\"}"))
                .andExpect(status().isBadRequest());
    }
}
