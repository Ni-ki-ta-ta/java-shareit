package ru.practicum.shareit.booking;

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
import ru.practicum.shareit.booking.dto.BookItemRequestDto;
import ru.practicum.shareit.booking.dto.BookingState;

import java.time.LocalDateTime;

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

@SpringBootTest
@AutoConfigureMockMvc
class BookingControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";
    private static final String FUTURE = "2030-01-01T10:00:00";
    private static final String FUTURE_END = "2030-01-02T10:00:00";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingClient bookingClient;

    @Test
    void createShouldReturn201AndDelegateToClient() throws Exception {
        when(bookingClient.create(eq(2L), any(BookItemRequestDto.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body((Object) objectMapper.readValue(
                        "{\"id\":5,\"status\":\"WAITING\"}", Object.class)));

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(FUTURE, FUTURE_END)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("WAITING"));

        verify(bookingClient).create(eq(2L), any(BookItemRequestDto.class));
    }

    @Test
    void createShouldReturn400WhenStartIsMissing() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":10,\"end\":\"" + FUTURE_END + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenEndIsMissing() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":10,\"start\":\"" + FUTURE + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenStartIsInPast() throws Exception {
        String pastStart = LocalDateTime.now().minusDays(1).withNano(0).toString();

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(pastStart, FUTURE_END)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenEndIsInPast() throws Exception {
        String pastEnd = LocalDateTime.now().minusDays(1).withNano(0).toString();

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(FUTURE, pastEnd)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenEndIsNotAfterStart() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(FUTURE, FUTURE)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenItemIdIsMissing() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"start\":\"" + FUTURE + "\",\"end\":\"" + FUTURE_END + "\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void createShouldReturn400WhenDateCannotBeParsed() throws Exception {
        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson("not-a-date", FUTURE_END)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void approveShouldReturn200AndDelegateToClient() throws Exception {
        when(bookingClient.approve(1L, 5L, true))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue(
                        "{\"id\":5,\"status\":\"APPROVED\"}", Object.class)));

        mockMvc.perform(patch("/bookings/5").header(USER_HEADER, 1L).param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(bookingClient).approve(1L, 5L, true);
    }

    @Test
    void approveShouldReturn400WhenParameterIsMissing() throws Exception {
        mockMvc.perform(patch("/bookings/5").header(USER_HEADER, 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void getByIdShouldReturnBooking() throws Exception {
        when(bookingClient.getById(2L, 5L))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("{\"id\":5}", Object.class)));

        mockMvc.perform(get("/bookings/5").header(USER_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));

        verify(bookingClient).getById(2L, 5L);
    }

    @Test
    void getByBookerShouldUseAllStateByDefault() throws Exception {
        when(bookingClient.getByBooker(2L, BookingState.ALL, 0, 10))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(bookingClient).getByBooker(2L, BookingState.ALL, 0, 10);
    }

    @Test
    void getByBookerShouldPassStateAndPagination() throws Exception {
        when(bookingClient.getByBooker(2L, BookingState.WAITING, 5, 20))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/bookings")
                        .header(USER_HEADER, 2L)
                        .param("state", "waiting")
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(bookingClient).getByBooker(2L, BookingState.WAITING, 5, 20);
    }

    @Test
    void getByBookerShouldReturn400ForUnknownState() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.description").value("Unknown state: UNKNOWN"));

        verifyNoInteractions(bookingClient);
    }

    @Test
    void getByBookerShouldReturn400ForNegativeFrom() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L).param("from", "-1"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void getByBookerShouldReturn400ForZeroSize() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L).param("size", "0"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingClient);
    }

    @Test
    void getByOwnerShouldDelegateToClient() throws Exception {
        when(bookingClient.getByOwner(1L, BookingState.ALL, 0, 10))
                .thenReturn(ResponseEntity.ok((Object) objectMapper.readValue("[]", Object.class)));

        mockMvc.perform(get("/bookings/owner").header(USER_HEADER, 1L))
                .andExpect(status().isOk());

        verify(bookingClient).getByOwner(1L, BookingState.ALL, 0, 10);
    }

    private String bookingJson(String start, String end) {
        return "{\"itemId\":10,\"start\":\"" + start + "\",\"end\":\"" + end + "\"}";
    }
}
