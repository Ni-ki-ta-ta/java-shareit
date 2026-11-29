package ru.practicum.shareit.item;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.dto.ItemWithBookingsDto;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ItemServiceIntegrationTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private ItemRequestRepository itemRequestRepository;

    @Autowired
    private UserService userService;

    private User owner;
    private User booker;

    @BeforeEach
    void setUp() {
        owner = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Владелец", uniqueEmail())).getId());
        booker = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Арендатор", uniqueEmail())).getId());
    }

    @Test
    void createShouldPersistItemLinkedToRequest() {
        ItemRequest request = itemRequestRepository.save(ItemRequest.builder()
                .description("Нужна дрель")
                .requestor(booker)
                .created(LocalDateTime.now())
                .build());

        ItemDto created = itemService.create(owner.getId(), ItemDto.builder()
                .name("Дрель")
                .description("Мощная дрель")
                .available(true)
                .requestId(request.getId())
                .build());

        assertNotNull(created.getId());
        assertEquals(request.getId(), created.getRequestId());
        assertTrue(itemRepository.findById(created.getId()).isPresent());
    }

    @Test
    void createShouldFailForUnknownRequest() {
        assertThrows(NotFoundException.class, () -> itemService.create(owner.getId(),
                ItemDto.builder().name("Дрель").description("Мощная").available(true)
                        .requestId(999_999L).build()));
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        ItemDto created = createItem("Дрель", "Мощная", true);

        ItemDto updated = itemService.update(owner.getId(), created.getId(),
                ItemDto.builder().name("Перфоратор").available(false).build());

        assertEquals("Перфоратор", updated.getName());
        assertEquals("Мощная", updated.getDescription());
        assertFalse(updated.getAvailable());
        assertThrows(NotFoundException.class, () -> itemService.update(booker.getId(), created.getId(),
                ItemDto.builder().name("Чужая вещь").build()));
    }

    @Test
    void getByIdShouldReturnCommentsAndHideBookingsFromStrangers() {
        ItemDto created = createItem("Дрель", "Мощная", true);
        Booking booking = saveBooking(created.getId(), LocalDateTime.now().minusDays(3),
                LocalDateTime.now().minusDays(2), Booking.Status.APPROVED);
        commentRepository.save(Comment.builder()
                .text("Хорошая дрель")
                .item(itemRepository.findById(created.getId()).orElseThrow())
                .author(booker)
                .created(LocalDateTime.now())
                .build());

        ItemWithBookingsDto forOwner = itemService.getById(owner.getId(), created.getId());
        ItemWithBookingsDto forStranger = itemService.getById(booker.getId(), created.getId());

        assertEquals(1, forOwner.getComments().size());
        assertEquals("Хорошая дрель", forOwner.getComments().get(0).getText());
        assertEquals(booking.getId(), forOwner.getLastBooking().getId());
        assertNull(forOwner.getNextBooking());
        assertNull(forStranger.getLastBooking());
        assertNull(forStranger.getNextBooking());
    }

    @Test
    void getByOwnerShouldReturnOnlyOwnItemsWithBookingMetadata() {
        ItemDto first = createItem("Дрель", "Мощная", true);
        createItem("Пила", "Острая", true);
        saveBooking(first.getId(), LocalDateTime.now().minusDays(3),
                LocalDateTime.now().minusDays(2), Booking.Status.APPROVED);
        saveBooking(first.getId(), LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), Booking.Status.APPROVED);

        List<ItemWithBookingsDto> items = itemService.getByOwner(owner.getId(), 0, 10);

        assertEquals(2, items.size());
        ItemWithBookingsDto itemWithBookings = items.stream()
                .filter(item -> item.getId().equals(first.getId()))
                .findFirst()
                .orElseThrow();
        assertNotNull(itemWithBookings.getLastBooking());
        assertNotNull(itemWithBookings.getNextBooking());
        assertEquals(0, itemService.getByOwner(booker.getId(), 0, 10).size());
    }

    @Test
    void searchShouldReturnOnlyAvailableItemsIgnoringCase() {
        String token = UUID.randomUUID().toString().replace("-", "");
        createItem("Drill" + token, "Powerful tool", true);
        createItem("drill" + token + "broken", "Powerful tool", false);

        assertEquals(1, itemService.search("DRILL" + token.toUpperCase(), 0, 10).size());
        assertTrue(itemService.search("   ", 0, 10).isEmpty());
    }

    @Test
    void paginationShouldLimitItemsAndSearchResults() {
        String token = "pagetoken" + UUID.randomUUID().toString().replace("-", "");
        createItem("Вещь A", "about " + token, true);
        createItem("Вещь B", "about " + token, true);
        createItem("Вещь C", "about " + token, true);

        assertEquals(2, itemService.getByOwner(owner.getId(), 0, 2).size());
        assertEquals(1, itemService.getByOwner(owner.getId(), 2, 2).size());
        assertTrue(itemService.getByOwner(owner.getId(), 10, 2).isEmpty());

        assertEquals(2, itemService.search(token, 0, 2).size());
        assertEquals(1, itemService.search(token, 2, 2).size());
    }

    @Test
    void addCommentShouldRequireCompletedBooking() {
        ItemDto created = createItem("Дрель", "Мощная", true);

        assertThrows(IllegalArgumentException.class,
                () -> itemService.addComment(booker.getId(), created.getId(), "Отзыв"));

        saveBooking(created.getId(), LocalDateTime.now().minusDays(2),
                LocalDateTime.now().minusDays(1), Booking.Status.APPROVED);
        CommentDto comment = itemService.addComment(booker.getId(), created.getId(), "Отличная дрель");

        assertNotNull(comment.getId());
        assertEquals("Арендатор", comment.getAuthorName());
        assertEquals(1, commentRepository.findByItem_IdOrderByCreatedDesc(created.getId()).size());
    }

    @Test
    void getByIdShouldThrowForUnknownItem() {
        assertThrows(NotFoundException.class, () -> itemService.getById(owner.getId(), 999_999L));
    }

    private ItemDto createItem(String name, String description, boolean available) {
        return itemService.create(owner.getId(), ItemDto.builder()
                .name(name)
                .description(description)
                .available(available)
                .build());
    }

    private Booking saveBooking(Long itemId, LocalDateTime start, LocalDateTime end, Booking.Status status) {
        return bookingRepository.save(Booking.builder()
                .start(start)
                .end(end)
                .item(itemRepository.findById(itemId).orElseThrow())
                .booker(booker)
                .status(status)
                .build());
    }

    private String uniqueEmail() {
        return UUID.randomUUID().toString().replace("-", "") + "@example.org";
    }
}
