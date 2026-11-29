package ru.practicum.shareit.user;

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
import ru.practicum.shareit.user.dto.UpdateUserDto;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserClient userClient;

    @Test
    void createShouldReturn201AndDelegateToClient() throws Exception {
        when(userClient.create(any(UserDto.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(
                        (Object) objectMapper.readValue(
                                "{\"id\":1,\"name\":\"Иван\",\"email\":\"ivan@mail.ru\"}", Object.class)));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new UserDto(null, "Иван", "ivan@mail.ru"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ivan@mail.ru"));

        verify(userClient).create(any(UserDto.class));
    }

    @Test
    void createShouldReturn400WhenNameIsMissing() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"ivan@mail.ru\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.description").isNotEmpty());

        verifyNoInteractions(userClient);
    }

    @Test
    void createShouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \",\"email\":\"ivan@mail.ru\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void createShouldReturn400WhenEmailIsInvalid() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Иван\",\"email\":\"user.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(userClient);
    }

    @Test
    void createShouldReturn400WhenBodyIsNotReadable() throws Exception {
        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not a json}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void updateShouldReturn200AndDelegateToClient() throws Exception {
        when(userClient.update(eq(1L), any(UpdateUserDto.class)))
                .thenReturn(ResponseEntity.ok().body(
                        (Object) objectMapper.readValue(
                                "{\"id\":1,\"name\":\"Пётр\",\"email\":\"ivan@mail.ru\"}", Object.class)));

        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Пётр\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Пётр"));

        verify(userClient).update(eq(1L), any(UpdateUserDto.class));
    }

    @Test
    void updateShouldReturn400WhenNameIsBlank() throws Exception {
        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void updateShouldReturn400WhenEmailIsInvalid() throws Exception {
        mockMvc.perform(patch("/users/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"broken\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userClient);
    }

    @Test
    void getByIdShouldReturn200() throws Exception {
        when(userClient.getById(1L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue(
                        "{\"id\":1,\"name\":\"Иван\"}", Object.class)));

        mockMvc.perform(get("/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userClient).getById(1L);
    }

    @Test
    void getAllShouldReturnList() throws Exception {
        when(userClient.getAll()).thenReturn(ResponseEntity.ok((Object) List.of()));

        mockMvc.perform(get("/users"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(userClient).getAll();
    }

    @Test
    void deleteShouldReturn204() throws Exception {
        when(userClient.delete(1L)).thenReturn(ResponseEntity.noContent().build());

        mockMvc.perform(delete("/users/1"))
                .andExpect(status().isNoContent());

        verify(userClient).delete(1L);
    }

    @Test
    void getByIdShouldPassServerErrorStatusThrough() throws Exception {
        when(userClient.getById(99L))
                .thenReturn(ResponseEntity.status(HttpStatus.NOT_FOUND).body(
                        (Object) objectMapper.readValue("{\"error\":\"Not Found\"}", Object.class)));

        mockMvc.perform(get("/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }
}
