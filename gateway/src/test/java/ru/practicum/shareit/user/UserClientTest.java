package ru.practicum.shareit.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.shareit.user.dto.UpdateUserDto;
import ru.practicum.shareit.user.dto.UserDto;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class UserClientTest {

    private static final String BASE_URL = "http://localhost:9090/users";

    private MockRestServiceServer server;
    private UserClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .uriTemplateHandler(new DefaultUriBuilderFactory(BASE_URL))
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new UserClient(rest);
    }

    @Test
    void createShouldPostUser() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"name\":\"Иван\",\"email\":\"ivan@mail.ru\"}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":1}"));

        ResponseEntity<Object> response = client.create(new UserDto(null, "Иван", "ivan@mail.ru"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        server.verify();
    }

    @Test
    void updateShouldPatchUserAndSendUserHeader() {
        server.expect(requestTo(BASE_URL + "/7"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(header("X-Sharer-User-Id", "7"))
                .andRespond(withSuccess("{\"id\":7}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.update(7L, new UpdateUserDto("Пётр", null));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        server.verify();
    }

    @Test
    void getByIdShouldReturnUser() {
        server.expect(requestTo(BASE_URL + "/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":7}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getById(7L).getStatusCode());
        server.verify();
    }

    @Test
    void getAllShouldReturnUsers() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getAll().getStatusCode());
        server.verify();
    }

    @Test
    void deleteShouldSendDeleteRequest() {
        server.expect(requestTo(BASE_URL + "/7"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        assertEquals(HttpStatus.NO_CONTENT, client.delete(7L).getStatusCode());
        server.verify();
    }

    @Test
    void serverErrorShouldBePassedThroughWithBody() {
        server.expect(requestTo(BASE_URL + "/404"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Not Found\"}"));

        ResponseEntity<Object> response = client.getById(404L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        server.verify();
    }

    @Test
    void conflictFromServerShouldKeepBody() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(containsString("ivan@mail.ru")))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Conflict\"}"));

        ResponseEntity<Object> response = client.create(new UserDto(null, "Иван", "ivan@mail.ru"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("{\"error\":\"Conflict\"}", response.getBody());
    }

    @Test
    void requestShouldContainJsonContentType() {
        server.expect(requestTo(BASE_URL))
                .andExpect(header("Content-Type", equalTo(MediaType.APPLICATION_JSON_VALUE)))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.getAll();

        server.verify();
    }
}
