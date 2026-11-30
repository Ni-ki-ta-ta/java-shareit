package ru.practicum.shareit.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {

    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private BookingServiceImpl bookingService;

    private User owner;
    private User booker;
    private Item item;

    @BeforeEach
    void setUp() {
        owner = User.builder().id(1L).name("Owner").email("owner@mail.ru").build();
        booker = User.builder().id(2L).name("Booker").email("booker@mail.ru").build();
        item = Item.builder().id(10L).name("Drill").description("Tool")
                .available(true).owner(owner).build();
    }

    @Test
    void createShouldSaveWaitingBookingAndReturnDto() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusDays(2);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking saved = invocation.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        BookingDto result = bookingService.create(2L, new BookingCreateDto(start, end, 10L));

        assertEquals(100L, result.getId());
        assertEquals("WAITING", result.getStatus());
        assertEquals(start, result.getStart());
        assertEquals(end, result.getEnd());
        assertEquals(10L, result.getItem().getId());
        assertEquals(2L, result.getBooker().getId());
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void createShouldRejectBookingByItemOwner() {
        when(userService.getUserOrThrow(1L)).thenReturn(owner);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(1L,
                new BookingCreateDto(LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createShouldRejectUnavailableItem() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        item.setAvailable(false);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(2L,
                new BookingCreateDto(LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createShouldRejectStartInPast() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        LocalDateTime now = LocalDateTime.now();

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(2L,
                new BookingCreateDto(now.minusDays(1), now.plusDays(1), 10L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createShouldRejectEndBeforeStart() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(2L,
                new BookingCreateDto(start, start, 10L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createShouldRejectMissingDates() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(2L,
                new BookingCreateDto(null, LocalDateTime.now().plusDays(1), 10L)));
        assertThrows(IllegalArgumentException.class, () -> bookingService.create(2L,
                new BookingCreateDto(LocalDateTime.now().plusDays(1), null, 10L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createShouldThrowWhenItemDoesNotExist() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(itemRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> bookingService.create(2L,
                new BookingCreateDto(LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 404L)));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void approveShouldSetApprovedStatusForOwner() {
        Booking booking = booking(5L, Booking.Status.WAITING);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        assertEquals("APPROVED", bookingService.approve(1L, 5L, true).getStatus());
    }

    @Test
    void approveShouldSetRejectedStatusForOwner() {
        Booking booking = booking(5L, Booking.Status.WAITING);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        assertEquals("REJECTED", bookingService.approve(1L, 5L, false).getStatus());
    }

    @Test
    void approveShouldRejectNonOwner() {
        Booking booking = booking(5L, Booking.Status.WAITING);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        assertThrows(ForbiddenException.class, () -> bookingService.approve(2L, 5L, true));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void approveShouldRejectAlreadyProcessedBooking() {
        Booking booking = booking(5L, Booking.Status.APPROVED);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        assertThrows(IllegalArgumentException.class, () -> bookingService.approve(1L, 5L, false));
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void approveShouldThrowWhenBookingDoesNotExist() {
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> bookingService.approve(1L, 404L, true));
    }

    @Test
    void getByIdShouldAllowBookerAndOwner() {
        Booking booking = booking(5L, Booking.Status.WAITING);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        assertEquals(5L, bookingService.getById(2L, 5L).getId());
        assertEquals(5L, bookingService.getById(1L, 5L).getId());
    }

    @Test
    void getByIdShouldRejectUnrelatedUser() {
        Booking booking = booking(5L, Booking.Status.WAITING);
        when(bookingRepository.findById(5L)).thenReturn(Optional.of(booking));

        assertThrows(NotFoundException.class, () -> bookingService.getById(3L, 5L));
    }

    @Test
    void getByIdShouldThrowWhenBookingDoesNotExist() {
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> bookingService.getById(2L, 404L));
    }

    @Test
    void getByBookerShouldReturnAllWithNewestFirstSort() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        Booking first = booking(1L, Booking.Status.WAITING);
        Booking second = booking(2L, Booking.Status.APPROVED);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class)))
                .thenReturn(List.of(first, second));

        List<BookingDto> result = bookingService.getByBooker(2L, BookingState.ALL, 0, 10);

        assertEquals(2, result.size());
        verify(bookingRepository).findByBooker_Id(eq(2L), eq(Sort.by(Sort.Direction.DESC, "start")));
    }

    @Test
    void getByBookerShouldApplyPagination() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        Booking first = booking(1L, Booking.Status.WAITING);
        Booking second = booking(2L, Booking.Status.WAITING);
        Booking third = booking(3L, Booking.Status.WAITING);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class)))
                .thenReturn(List.of(first, second, third));

        List<BookingDto> result = bookingService.getByBooker(2L, BookingState.ALL, 1, 1);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getId());
    }

    @Test
    void getByBookerShouldReturnEmptyPageWhenFromIsOutOfBounds() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class)))
                .thenReturn(List.of(booking(1L, Booking.Status.WAITING)));

        assertTrue(bookingService.getByBooker(2L, BookingState.ALL, 10, 10).isEmpty());
    }

    @Test
    void getByBookerShouldRejectInvalidPagination() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class))).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class,
                () -> bookingService.getByBooker(2L, BookingState.ALL, -1, 10));
    }

    @Test
    void getByBookerShouldFilterCurrentBookings() {
        LocalDateTime now = LocalDateTime.now();
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class))).thenReturn(List.of(
                bookingWithDates(1L, Booking.Status.APPROVED, now.minusDays(3), now.minusDays(2)),
                bookingWithDates(2L, Booking.Status.APPROVED, now.minusHours(1), now.plusHours(1)),
                bookingWithDates(3L, Booking.Status.APPROVED, now.plusDays(1), now.plusDays(2))));

        List<BookingDto> result = bookingService.getByBooker(2L, BookingState.CURRENT, 0, 10);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getId());
    }

    @Test
    void getByBookerShouldFilterPastBookings() {
        LocalDateTime now = LocalDateTime.now();
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class))).thenReturn(List.of(
                bookingWithDates(1L, Booking.Status.APPROVED, now.minusDays(3), now.minusDays(2)),
                bookingWithDates(2L, Booking.Status.APPROVED, now.minusHours(1), now.plusHours(1))));

        List<BookingDto> result = bookingService.getByBooker(2L, BookingState.PAST, 0, 10);

        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).getId());
    }

    @Test
    void getByBookerShouldFilterFutureBookings() {
        LocalDateTime now = LocalDateTime.now();
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class))).thenReturn(List.of(
                bookingWithDates(1L, Booking.Status.APPROVED, now.minusHours(1), now.plusHours(1)),
                bookingWithDates(2L, Booking.Status.APPROVED, now.plusDays(1), now.plusDays(2))));

        List<BookingDto> result = bookingService.getByBooker(2L, BookingState.FUTURE, 0, 10);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getId());
    }

    @Test
    void getByBookerShouldFilterWaitingAndRejectedBookings() {
        when(userService.getUserOrThrow(2L)).thenReturn(booker);
        Booking rejected = booking(1L, Booking.Status.REJECTED);
        Booking waiting = booking(2L, Booking.Status.WAITING);
        when(bookingRepository.findByBooker_Id(eq(2L), any(Sort.class)))
                .thenReturn(List.of(rejected, waiting));

        assertEquals(1, bookingService.getByBooker(2L, BookingState.WAITING, 0, 10).size());
        assertEquals(1, bookingService.getByBooker(2L, BookingState.REJECTED, 0, 10).size());
    }

    @Test
    void getByOwnerShouldFilterWaitingBookings() {
        when(userService.getUserOrThrow(1L)).thenReturn(owner);
        when(bookingRepository.findByItem_Owner_Id(eq(1L), any(Sort.class))).thenReturn(List.of(
                booking(1L, Booking.Status.WAITING),
                booking(2L, Booking.Status.APPROVED)));

        List<BookingDto> result = bookingService.getByOwner(1L, BookingState.WAITING, 0, 10);

        assertEquals(1, result.size());
        assertEquals("WAITING", result.get(0).getStatus());
    }

    @Test
    void getByOwnerShouldReturnAllBookingsRegardlessOfStatusAndDates() {
        LocalDateTime now = LocalDateTime.now();
        when(userService.getUserOrThrow(1L)).thenReturn(owner);
        when(bookingRepository.findByItem_Owner_Id(eq(1L), any(Sort.class))).thenReturn(List.of(
                bookingWithDates(1L, Booking.Status.REJECTED, now.minusDays(3), now.minusDays(2)),
                bookingWithDates(2L, Booking.Status.WAITING, now.minusHours(1), now.plusHours(1)),
                bookingWithDates(3L, Booking.Status.APPROVED, now.plusDays(1), now.plusDays(2))));

        assertEquals(3, bookingService.getByOwner(1L, BookingState.ALL, 0, 10).size());
    }

    @Test
    void getByBookerShouldThrowForUnknownUser() {
        when(userService.getUserOrThrow(404L)).thenThrow(new NotFoundException("not found"));

        assertThrows(NotFoundException.class,
                () -> bookingService.getByBooker(404L, BookingState.ALL, 0, 10));
        verifyNoInteractions(bookingRepository);
    }

    @Test
    void getByOwnerShouldThrowForUnknownUser() {
        when(userService.getUserOrThrow(404L)).thenThrow(new NotFoundException("not found"));

        assertThrows(NotFoundException.class,
                () -> bookingService.getByOwner(404L, BookingState.ALL, 0, 10));
        verifyNoInteractions(bookingRepository);
    }

    private Booking booking(Long id, Booking.Status status) {
        return Booking.builder().id(id).start(LocalDateTime.now().plusDays(1))
                .end(LocalDateTime.now().plusDays(2)).item(item).booker(booker).status(status).build();
    }

    private Booking bookingWithDates(Long id, Booking.Status status,
                                     LocalDateTime start, LocalDateTime end) {
        return Booking.builder()
                .id(id)
                .start(start)
                .end(end)
                .item(item)
                .booker(booker)
                .status(status)
                .build();
    }
}
