package ru.practicum.shareit.request;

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
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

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

@SpringBootTest
@AutoConfigureMockMvc
class ItemRequestControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private RequestClient requestClient;

    @Test
    void createShouldReturn201AndDelegateToClient() throws Exception {
        when(requestClient.create(eq(1L), any(ItemRequestCreateDto.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body((Object) objectMapper.readValue(
                        "{\"id\":5,\"description\":\"Нужна дрель\",\"items\":[]}", Object.class)));

        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Нужна дрель\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));

        verify(requestClient).create(eq(1L), any(ItemRequestCreateDto.class));
    }

    @Test
    void createShouldReturn400WhenDescriptionIsBlank() throws Exception {
        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(requestClient);
    }

    @Test
    void createShouldReturn400WhenDescriptionIsTooLong() throws Exception {
        mockMvc.perform(post("/requests")
                        .header(USER_HEADER, 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"" + "a".repeat(1025) + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(requestClient);
    }

    @Test
    void getOwnShouldReturnRequests() throws Exception {
        when(requestClient.getOwn(1L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[{\"id\":5}]", Object.class)));

        mockMvc.perform(get("/requests").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5));

        verify(requestClient).getOwn(1L);
    }

    @Test
    void getOtherShouldPassPagination() throws Exception {
        when(requestClient.getOther(1L, 5, 20))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/requests/all")
                        .header(USER_HEADER, 1L)
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(requestClient).getOther(1L, 5, 20);
    }

    @Test
    void getOtherShouldReturn400ForNegativeFrom() throws Exception {
        mockMvc.perform(get("/requests/all").header(USER_HEADER, 1L).param("from", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(requestClient);
    }

    @Test
    void getOtherShouldReturn400ForZeroSize() throws Exception {
        mockMvc.perform(get("/requests/all").header(USER_HEADER, 1L).param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(requestClient);
    }

    @Test
    void getByIdShouldPassUserWhenHeaderIsPresent() throws Exception {
        when(requestClient.getById(1L, 5L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("{\"id\":5}", Object.class)));

        mockMvc.perform(get("/requests/5").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));

        verify(requestClient).getById(1L, 5L);
    }

    @Test
    void getByIdShouldWorkWithoutHeader() throws Exception {
        when(requestClient.getById(5L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("{\"id\":5}", Object.class)));

        mockMvc.perform(get("/requests/5"))
                .andExpect(status().isOk());

        verify(requestClient).getById(5L);
    }

    @Test
    void getByIdShouldPassNotFoundThrough() throws Exception {
        when(requestClient.getById(404L))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                        (Object) objectMapper.readValue("{\"error\":\"Not Found\"}", Object.class)));

        mockMvc.perform(get("/requests/404"))
                .andExpect(status().isNotFound());
    }
}
