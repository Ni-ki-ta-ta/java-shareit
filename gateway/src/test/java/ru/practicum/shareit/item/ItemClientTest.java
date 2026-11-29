package ru.practicum.shareit.item;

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
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.UpdateItemDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ItemClientTest {

    private static final String BASE_URL = "http://localhost:9090/items";

    private MockRestServiceServer server;
    private ItemClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .uriTemplateHandler(new DefaultUriBuilderFactory(BASE_URL))
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new ItemClient(rest);
    }

    @Test
    void createShouldPostItemWithUserHeader() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andExpect(content().json("{\"name\":\"Дрель\",\"available\":true}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":10}"));

        ResponseEntity<Object> response = client.create(1L, new ItemDto(null, "Дрель", "Мощная", true, null));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        server.verify();
    }

    @Test
    void updateShouldPatchItem() {
        server.expect(requestTo(BASE_URL + "/10"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withSuccess("{\"id\":10}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK,
                client.update(1L, 10L, new UpdateItemDto("Новая дрель", null, null, null)).getStatusCode());
        server.verify();
    }

    @Test
    void getByIdShouldWorkWithAndWithoutUserHeader() {
        server.expect(requestTo(BASE_URL + "/10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":10}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/10"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "1"))
                .andRespond(withSuccess("{\"id\":10}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getById(10L).getStatusCode());
        assertEquals(HttpStatus.OK, client.getById(1L, 10L).getStatusCode());
        server.verify();
    }

    @Test
    void getByOwnerShouldReturnList() {
        server.expect(requestTo(BASE_URL + "?from=0&size=10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getByOwner(1L, 0, 10).getStatusCode());
        server.verify();
    }

    @Test
    void searchShouldEncodeTextAsQueryParameter() {
        server.expect(requestTo(BASE_URL + "/search?text=drill&from=5&size=20"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.search("drill", 5, 20).getStatusCode());
        server.verify();
    }

    @Test
    void addCommentShouldPostComment() {
        server.expect(requestTo(BASE_URL + "/10/comment"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"text\":\"Отлично\"}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":5}"));

        ResponseEntity<Object> response = client.addComment(2L, 10L, new CommentDto("Отлично"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        server.verify();
    }

    @Test
    void notFoundFromServerShouldBePassedThrough() {
        server.expect(requestTo(BASE_URL + "/404"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Not Found\"}"));

        ResponseEntity<Object> response = client.getById(404L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("{\"error\":\"Not Found\"}", response.getBody());
        server.verify();
    }
}
