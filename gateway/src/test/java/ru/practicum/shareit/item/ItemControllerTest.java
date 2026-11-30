package ru.practicum.shareit.item;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.UpdateItemDto;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ItemControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ItemClient itemClient;

    @Test
    void createShouldReturn201AndDelegateToClient() throws Exception {
        when(itemClient.create(eq(1L), any(ItemDto.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body((Object) objectMapper.readValue(
                        "{\"id\":10,\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true}",
                        Object.class)));

        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));

        verify(itemClient).create(eq(1L), any(ItemDto.class));
    }

    @Test
    void createShouldReturn400WhenNameIsMissing() throws Exception {
        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(itemClient);
    }

    @Test
    void createShouldReturn400WhenDescriptionIsMissing() throws Exception {
        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"available\":true}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void createShouldReturn400WhenAvailableIsMissing() throws Exception {
        mockMvc.perform(post("/items")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void createShouldReturn400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(post("/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Дрель\",\"description\":\"Мощная\",\"available\":true}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void updateShouldReturn200AndDelegateToClient() throws Exception {
        when(itemClient.update(eq(1L), eq(10L), any(UpdateItemDto.class)))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue(
                        "{\"id\":10,\"name\":\"Новая дрель\"}", Object.class)));

        mockMvc.perform(patch("/items/10")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Новая дрель\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Новая дрель"));

        verify(itemClient).update(eq(1L), eq(10L), any(UpdateItemDto.class));
    }

    @Test
    void updateShouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(patch("/items/10")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void getByIdShouldUseUserHeaderWhenPresent() throws Exception {
        when(itemClient.getById(1L, 10L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("{\"id\":10}", Object.class)));

        mockMvc.perform(get("/items/10").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10));

        verify(itemClient).getById(1L, 10L);
    }

    @Test
    void getByIdShouldWorkWithoutUserHeader() throws Exception {
        when(itemClient.getById(10L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("{\"id\":10}", Object.class)));

        mockMvc.perform(get("/items/10"))
                .andExpect(status().isOk());

        verify(itemClient).getById(10L);
    }

    @Test
    void getByOwnerShouldReturnItems() throws Exception {
        when(itemClient.getByOwner(1L, 0, 10))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[{\"id\":10}]", Object.class)));

        mockMvc.perform(get("/items").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        verify(itemClient).getByOwner(1L, 0, 10);
    }

    @Test
    void getByOwnerShouldPassPagination() throws Exception {
        when(itemClient.getByOwner(1L, 5, 20))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/items")
                        .header(USER_HEADER, 1L)
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(itemClient).getByOwner(1L, 5, 20);
    }

    @Test
    void getByOwnerShouldReturn400ForNegativeFrom() throws Exception {
        mockMvc.perform(get("/items").header(USER_HEADER, 1L).param("from", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void getByOwnerShouldReturn400ForZeroSize() throws Exception {
        mockMvc.perform(get("/items").header(USER_HEADER, 1L).param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void searchShouldPassTextToClient() throws Exception {
        when(itemClient.search("дрель", 0, 10))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[{\"id\":10}]", Object.class)));

        mockMvc.perform(get("/items/search").param("text", "дрель"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10));

        verify(itemClient).search("дрель", 0, 10);
    }

    @Test
    void searchShouldPassPagination() throws Exception {
        when(itemClient.search("дрель", 5, 20))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/items/search")
                        .param("text", "дрель")
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(itemClient).search("дрель", 5, 20);
    }

    @Test
    void searchShouldReturn400ForInvalidPagination() throws Exception {
        mockMvc.perform(get("/items/search").param("text", "дрель").param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void searchShouldReturnEmptyListForBlankTextWithoutCallingClient() throws Exception {
        mockMvc.perform(get("/items/search").param("text", "   "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verifyNoInteractions(itemClient);
    }

    @Test
    void searchShouldReturn400WhenTextIsMissing() throws Exception {
        mockMvc.perform(get("/items/search"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void addCommentShouldReturn201AndDelegateToClient() throws Exception {
        when(itemClient.addComment(eq(2L), eq(10L), any(CommentDto.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body((Object) objectMapper.readValue(
                        "{\"id\":5,\"text\":\"Отлично\",\"authorName\":\"Пётр\"}", Object.class)));

        mockMvc.perform(post("/items/10/comment")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"Отлично\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.text").value("Отлично"));

        verify(itemClient).addComment(eq(2L), eq(10L), any(CommentDto.class));
    }

    @Test
    void addCommentShouldReturn400WhenTextIsBlank() throws Exception {
        mockMvc.perform(post("/items/10/comment")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }

    @Test
    void addCommentShouldReturn400WhenTextIsTooLong() throws Exception {
        String text = "a".repeat(2049);

        mockMvc.perform(post("/items/10/comment")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"" + text + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(itemClient);
    }
}
