package ru.practicum.shareit.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.practicum.shareit.booking.dto.BookingBookerDto;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingItemDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;

import java.time.LocalDateTime;
import java.util.List;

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

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    private static final String USER_HEADER = "X-Sharer-User-Id";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingService bookingService;

    @Test
    void createShouldReturn201() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        LocalDateTime end = start.plusDays(1);
        when(bookingService.create(eq(2L), any(BookingCreateDto.class)))
                .thenReturn(bookingDto(5L, start, end, "WAITING"));

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new BookingCreateDto(start, end, 10L))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("WAITING"))
                .andExpect(jsonPath("$.item.id").value(10))
                .andExpect(jsonPath("$.booker.id").value(2));
    }

    @Test
    void createShouldReturn400WhenServiceRejectsPeriod() throws Exception {
        when(bookingService.create(eq(2L), any(BookingCreateDto.class)))
                .thenThrow(new IllegalArgumentException("Дата начала бронирования должна быть в будущем"));

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":10,\"start\":\"2020-01-01T10:00:00\","
                                + "\"end\":\"2020-01-02T10:00:00\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createShouldReturn400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(post("/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":10,\"start\":\"2030-01-01T10:00:00\","
                                + "\"end\":\"2030-01-02T10:00:00\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void createShouldReturn404WhenItemDoesNotExist() throws Exception {
        when(bookingService.create(eq(2L), any(BookingCreateDto.class)))
                .thenThrow(new NotFoundException("Вещь с id=404 не найдена"));

        mockMvc.perform(post("/bookings")
                        .header(USER_HEADER, 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":404,\"start\":\"2030-01-01T10:00:00\","
                                + "\"end\":\"2030-01-02T10:00:00\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void approveShouldReturn200() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        when(bookingService.approve(1L, 5L, true))
                .thenReturn(bookingDto(5L, start, start.plusDays(1), "APPROVED"));

        mockMvc.perform(patch("/bookings/5").header(USER_HEADER, 1L).param("approved", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        verify(bookingService).approve(1L, 5L, true);
    }

    @Test
    void approveShouldReturn403ForNonOwner() throws Exception {
        when(bookingService.approve(3L, 5L, true))
                .thenThrow(new ForbiddenException("Подтвердить бронирование может только владелец вещи"));

        mockMvc.perform(patch("/bookings/5").header(USER_HEADER, 3L).param("approved", "true"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("Forbidden"));
    }

    @Test
    void approveShouldReturn400WhenParameterIsMissing() throws Exception {
        mockMvc.perform(patch("/bookings/5").header(USER_HEADER, 1L))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void getByIdShouldReturn200() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        when(bookingService.getById(2L, 5L))
                .thenReturn(bookingDto(5L, start, start.plusDays(1), "WAITING"));

        mockMvc.perform(get("/bookings/5").header(USER_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void getByIdShouldReturn404() throws Exception {
        when(bookingService.getById(2L, 404L))
                .thenThrow(new NotFoundException("Бронирование с id=404 не найдено"));

        mockMvc.perform(get("/bookings/404").header(USER_HEADER, 2L))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByBookerShouldReturnListWithDefaultParameters() throws Exception {
        when(bookingService.getByBooker(2L, BookingState.ALL, 0, 10)).thenReturn(List.of());

        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(bookingService).getByBooker(2L, BookingState.ALL, 0, 10);
    }

    @Test
    void getByBookerShouldPassStateAndPagination() throws Exception {
        when(bookingService.getByBooker(2L, BookingState.WAITING, 5, 20)).thenReturn(List.of());

        mockMvc.perform(get("/bookings")
                        .header(USER_HEADER, 2L)
                        .param("state", "WAITING")
                        .param("from", "5")
                        .param("size", "20"))
                .andExpect(status().isOk());

        verify(bookingService).getByBooker(2L, BookingState.WAITING, 5, 20);
    }

    @Test
    void getByBookerShouldReturn400ForUnknownState() throws Exception {
        mockMvc.perform(get("/bookings").header(USER_HEADER, 2L).param("state", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(bookingService);
    }

    @Test
    void getByOwnerShouldReturnList() throws Exception {
        when(bookingService.getByOwner(1L, BookingState.ALL, 0, 10)).thenReturn(List.of());

        mockMvc.perform(get("/bookings/owner").header(USER_HEADER, 1L))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(bookingService).getByOwner(1L, BookingState.ALL, 0, 10);
    }

    @Test
    void getByOwnerShouldReturn404ForUnknownUser() throws Exception {
        when(bookingService.getByOwner(404L, BookingState.ALL, 0, 10))
                .thenThrow(new NotFoundException("Пользователь с id=404 не найден"));

        mockMvc.perform(get("/bookings/owner").header(USER_HEADER, 404L))
                .andExpect(status().isNotFound());
    }

    private BookingDto bookingDto(Long id, LocalDateTime start, LocalDateTime end, String status) {
        return BookingDto.builder()
                .id(id)
                .start(start)
                .end(end)
                .item(new BookingItemDto(10L, "Дрель"))
                .booker(new BookingBookerDto(2L, "Пётр"))
                .status(status)
                .build();
    }
}
