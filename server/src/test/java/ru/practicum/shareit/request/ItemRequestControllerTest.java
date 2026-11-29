package ru.practicum.shareit.request;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestItemDto;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ItemRequestController.class)
class ItemRequestControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemRequestService itemRequestService;

    @Test
    void createShouldReturn201() throws Exception {
        when(itemRequestService.create(eq(1L), any(ItemRequestCreateDto.class)))
                .thenReturn(requestDto(5L, List.of()));

        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.description").value("Нужна дрель"))
                .andExpect(jsonPath("$.created").exists())
                .andExpect(jsonPath("$.items").isArray());

        verify(itemRequestService).create(eq(1L), any(ItemRequestCreateDto.class));
    }

    @Test
    void createShouldReturn400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(post("/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemRequestService);
    }

    @Test
    void createShouldReturn404ForUnknownUser() throws Exception {
        when(itemRequestService.create(eq(404L), any(ItemRequestCreateDto.class)))
                .thenThrow(new NotFoundException("Пользователь с id=404 не найден"));

        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 404L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getOwnRequestsShouldReturnList() throws Exception {
        when(itemRequestService.getOwnRequests(1L))
                .thenReturn(List.of(requestDto(5L, List.of(itemDto()))));

        mockMvc.perform(get("/requests").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].items[0].name").value("Дрель"));
    }

    @Test
    void getOtherRequestsShouldPassPagination() throws Exception {
        when(itemRequestService.getOtherRequests(1L, 5, 20)).thenReturn(List.of());

        mockMvc.perform(get("/requests/all")
                        .header(USER_HEADER, 1L)
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(itemRequestService).getOtherRequests(1L, 5, 20);
    }

    @Test
    void getByIdShouldReturnRequest() throws Exception {
        when(itemRequestService.getById(5L))
                .thenReturn(requestDto(5L, List.of(itemDto())));

        mockMvc.perform(get("/requests/5").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.items[0].ownerId").value(2));
    }

    @Test
    void getByIdShouldReturn404() throws Exception {
        when(itemRequestService.getById(404L))
                .thenThrow(new NotFoundException("Запрос вещи с id=404 не найден"));

        mockMvc.perform(get("/requests/404"))
                .andExpect(status().isNotFound());
    }

    private ItemRequestDto requestDto(Long id, List<ItemRequestItemDto> items) {
        return ItemRequestDto.builder()
                .id(id)
                .description("Нужна дрель")
                .created(LocalDateTime.now())
                .items(items)
                .build();
    }

    private ItemRequestItemDto itemDto() {
        return ItemRequestItemDto.builder().id(10L).name("Дрель").ownerId(2L).build();
    }
}
