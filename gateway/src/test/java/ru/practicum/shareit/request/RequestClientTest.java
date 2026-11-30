package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class RequestClientTest {

    private static final String BASE_URL = "http://localhost:9090/requests";

    private MockRestServiceServer server;
    private RequestClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .uriTemplateHandler(new DefaultUriBuilderFactory(BASE_URL))
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new RequestClient(rest);
    }

    @Test
    void createShouldPostRequest() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"description\":\"Нужна дрель\"}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":5}"));

        assertEquals(HttpStatus.CREATED,
                client.create(1L, new ItemRequestCreateDto("Нужна дрель")).getStatusCode());
        server.verify();
    }

    @Test
    void getOwnShouldGetRequests() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getOwn(1L).getStatusCode());
        server.verify();
    }

    @Test
    void getOtherShouldSendPagination() {
        server.expect(requestTo(BASE_URL + "/all?from=0&size=10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getOther(1L, 0, 10).getStatusCode());
        server.verify();
    }

    @Test
    void getByIdShouldWorkWithAndWithoutUser() {
        server.expect(requestTo(BASE_URL + "/5"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/5"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getById(5L).getStatusCode());
        assertEquals(HttpStatus.OK, client.getById(1L, 5L).getStatusCode());
        server.verify();
    }

    @Test
    void notFoundShouldBePassedThrough() {
        server.expect(requestTo(BASE_URL + "/404"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Not Found\"}"));

        assertEquals(HttpStatus.NOT_FOUND, client.getById(404L).getStatusCode());
        server.verify();
    }
}
