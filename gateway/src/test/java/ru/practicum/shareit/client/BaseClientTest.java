package ru.practicum.shareit.client;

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

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BaseClientTest {

    private static final String BASE_URL = "http://localhost:9090/test";

    private MockRestServiceServer server;
    private TestClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .uriTemplateHandler(new DefaultUriBuilderFactory(BASE_URL))
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new TestClient(rest);
    }

    @Test
    void getShouldNotSendUserHeaderWhenUserIsAbsent() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(request -> assertNull(request.getHeaders().getFirst("X-Sharer-User-Id")))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.get("").getStatusCode());
        server.verify();
    }

    @Test
    void getShouldSendQueryParameters() {
        server.expect(requestTo(BASE_URL + "?state=ALL&from=0&size=10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        client.get("?state={state}&from={from}&size={size}", 1L,
                Map.of("state", "ALL", "from", 0, "size", 10));

        server.verify();
    }

    @Test
    void postShouldSendBodyWithoutUser() {
        server.expect(requestTo(BASE_URL + "/body"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"name\":\"Дрель\"}"))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":1}"));

        ResponseEntity<Object> response = client.post("/body", Map.of("name", "Дрель"));

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        server.verify();
    }

    @Test
    void postShouldSendParametersAndBody() {
        server.expect(requestTo(BASE_URL + "/body?flag=true"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.post("/body?flag={flag}", 1L, Map.of("flag", true), Map.of("name", "Дрель"));

        server.verify();
    }

    @Test
    void patchShouldSendBodyWithoutUser() {
        server.expect(requestTo(BASE_URL + "/patch"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        ResponseEntity<Object> response = client.patch("/patch", Map.of("available", false));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        server.verify();
    }

    @Test
    void patchShouldSendParametersAndBody() {
        server.expect(requestTo(BASE_URL + "/patch?approved=true"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        client.patch("/patch?approved={approved}", 1L, Map.of("approved", true), null);

        server.verify();
    }

    @Test
    void deleteShouldSendParameters() {
        server.expect(requestTo(BASE_URL + "/delete?force=true"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        ResponseEntity<Object> response = client.delete("/delete?force={force}", 1L, Map.of("force", true));

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
        server.verify();
    }

    @Test
    void deleteShouldWorkWithoutUser() {
        server.expect(requestTo(BASE_URL + "/delete"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        assertEquals(HttpStatus.NO_CONTENT, client.delete("/delete").getStatusCode());
        server.verify();
    }

    private static class TestClient extends BaseClient {

        TestClient(RestTemplate rest) {
            super(rest);
        }

        @Override
        protected ResponseEntity<Object> get(String path) {
            return super.get(path);
        }

        @Override
        protected ResponseEntity<Object> get(String path, Long userId, Map<String, Object> parameters) {
            return super.get(path, userId, parameters);
        }

        @Override
        protected <T> ResponseEntity<Object> post(String path, T body) {
            return super.post(path, body);
        }

        @Override
        protected <T> ResponseEntity<Object> post(String path, Long userId,
                                                  Map<String, Object> parameters, T body) {
            return super.post(path, userId, parameters, body);
        }

        @Override
        protected <T> ResponseEntity<Object> patch(String path, T body) {
            return super.patch(path, body);
        }

        @Override
        protected <T> ResponseEntity<Object> patch(String path, Long userId,
                                                   Map<String, Object> parameters, T body) {
            return super.patch(path, userId, parameters, body);
        }

        @Override
        protected ResponseEntity<Object> delete(String path) {
            return super.delete(path);
        }

        @Override
        protected ResponseEntity<Object> delete(String path, Long userId, Map<String, Object> parameters) {
            return super.delete(path, userId, parameters);
        }
    }
}
