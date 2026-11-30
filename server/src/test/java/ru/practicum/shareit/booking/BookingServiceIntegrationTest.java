package ru.practicum.shareit.booking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class BookingServiceIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserService userService;

    private User owner;
    private User booker;
    private Long itemId;

    @BeforeEach
    void setUp() {
        owner = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Владелец", uniqueEmail())).getId());
        booker = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Арендатор", uniqueEmail())).getId());
        itemId = itemService.create(owner.getId(), ItemDto.builder()
                .name("Дрель")
                .description("Мощная")
                .available(true)
                .build()).getId();
    }

    @Test
    void createShouldPersistWaitingBooking() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        BookingDto created = bookingService.create(booker.getId(),
                new BookingCreateDto(start, start.plusDays(1), itemId));

        assertEquals("WAITING", created.getStatus());
        assertEquals(booker.getId(), created.getBooker().getId());
        assertEquals(itemId, created.getItem().getId());
        assertTrue(bookingRepository.findById(created.getId()).isPresent());
    }

    @Test
    void createShouldRejectUnavailableItemAndOwnItem() {
        Long unavailableId = itemService.create(owner.getId(), ItemDto.builder()
                .name("Пила")
                .description("Острая")
                .available(false)
                .build()).getId();
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusDays(1);

        assertThrows(IllegalArgumentException.class, () -> bookingService.create(booker.getId(),
                new BookingCreateDto(start, end, unavailableId)));
        assertThrows(IllegalArgumentException.class, () -> bookingService.create(owner.getId(),
                new BookingCreateDto(start, end, itemId)));
        assertThrows(NotFoundException.class, () -> bookingService.create(booker.getId(),
                new BookingCreateDto(start, end, 999_999L)));
    }

    @Test
    void approveShouldChangeStatusOnlyForOwner() {
        BookingDto created = createBooking();

        assertThrows(ForbiddenException.class,
                () -> bookingService.approve(booker.getId(), created.getId(), true));

        assertEquals("APPROVED", bookingService.approve(owner.getId(), created.getId(), true).getStatus());
        assertThrows(IllegalArgumentException.class,
                () -> bookingService.approve(owner.getId(), created.getId(), false));
    }

    @Test
    void getByIdShouldBeVisibleToBookerAndOwnerOnly() {
        BookingDto created = createBooking();

        assertEquals(created.getId(), bookingService.getById(booker.getId(), created.getId()).getId());
        assertEquals(created.getId(), bookingService.getById(owner.getId(), created.getId()).getId());

        User stranger = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Посторонний", uniqueEmail())).getId());

        assertThrows(NotFoundException.class,
                () -> bookingService.getById(stranger.getId(), created.getId()));
    }

    @Test
    void getByBookerShouldFilterByStateAndPaginate() {
        BookingDto first = createBooking();
        bookingService.approve(owner.getId(), first.getId(), true);

        assertEquals(1, bookingService.getByBooker(booker.getId(), BookingState.ALL, 0, 10).size());
        assertEquals(1, bookingService.getByBooker(booker.getId(), BookingState.FUTURE, 0, 10).size());
        assertTrue(bookingService.getByBooker(booker.getId(), BookingState.PAST, 0, 10).isEmpty());
        assertTrue(bookingService.getByBooker(booker.getId(), BookingState.WAITING, 0, 10).isEmpty());
        assertTrue(bookingService.getByBooker(booker.getId(), BookingState.REJECTED, 0, 10).isEmpty());
        assertTrue(bookingService.getByBooker(booker.getId(), BookingState.ALL, 10, 10).isEmpty());
    }

    @Test
    void getByOwnerShouldReturnBookingsOfOwnItems() {
        createBooking();

        assertEquals(1, bookingService.getByOwner(owner.getId(), BookingState.ALL, 0, 10).size());
        assertEquals(1, bookingService.getByOwner(owner.getId(), BookingState.WAITING, 0, 10).size());
        List<BookingDto> bookerBookings = bookingService.getByOwner(booker.getId(), BookingState.ALL, 0, 10);

        assertTrue(bookerBookings.isEmpty());
    }

    private BookingDto createBooking() {
        LocalDateTime start = LocalDateTime.now().plusDays(1).withNano(0);
        return bookingService.create(booker.getId(),
                new BookingCreateDto(start, start.plusDays(1), itemId));
    }

    private String uniqueEmail() {
        return UUID.randomUUID().toString().replace("-", "") + "@example.org";
    }
}
