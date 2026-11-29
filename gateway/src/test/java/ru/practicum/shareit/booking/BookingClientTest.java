package ru.practicum.shareit.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.DefaultUriBuilderFactory;
import ru.practicum.shareit.booking.dto.BookItemRequestDto;
import ru.practicum.shareit.booking.dto.BookingState;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BookingClientTest {

    private static final String BASE_URL = "http://localhost:9090/bookings";

    private MockRestServiceServer server;
    private BookingClient client;

    @BeforeEach
    void setUp() {
        RestTemplate rest = new RestTemplateBuilder()
                .uriTemplateHandler(new DefaultUriBuilderFactory(BASE_URL))
                .build();
        server = MockRestServiceServer.bindTo(rest).build();
        client = new BookingClient(rest);
    }

    @Test
    void createShouldPostBooking() {
        server.expect(requestTo(BASE_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CREATED)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"id\":5}"));

        LocalDateTime start = LocalDateTime.of(2030, 1, 1, 10, 0);
        LocalDateTime end = start.plusDays(1);

        assertEquals(HttpStatus.CREATED,
                client.create(2L, new BookItemRequestDto(10L, start, end)).getStatusCode());
        server.verify();
    }

    @Test
    void approveShouldPatchWithQueryParameter() {
        server.expect(requestTo(BASE_URL + "/5?approved=true"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.approve(1L, 5L, true).getStatusCode());
        server.verify();
    }

    @Test
    void getByIdShouldReturnBooking() {
        server.expect(requestTo(BASE_URL + "/5"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Sharer-User-Id", "2"))
                .andRespond(withSuccess("{\"id\":5}", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK, client.getById(2L, 5L).getStatusCode());
        server.verify();
    }

    @Test
    void getByBookerShouldSendStateAndPagination() {
        server.expect(requestTo(BASE_URL + "?state=WAITING&from=0&size=10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK,
                client.getByBooker(2L, BookingState.WAITING, 0, 10).getStatusCode());
        server.verify();
    }

    @Test
    void getByOwnerShouldSendStateAndPagination() {
        server.expect(requestTo(BASE_URL + "/owner?state=ALL&from=5&size=20"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        assertEquals(HttpStatus.OK,
                client.getByOwner(1L, BookingState.ALL, 5, 20).getStatusCode());
        server.verify();
    }

    @Test
    void forbiddenFromServerShouldBePassedThrough() {
        server.expect(requestTo(BASE_URL + "/5?approved=true"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withStatus(HttpStatus.FORBIDDEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Forbidden\"}"));

        assertEquals(HttpStatus.FORBIDDEN, client.approve(3L, 5L, true).getStatusCode());
        server.verify();
    }
}
