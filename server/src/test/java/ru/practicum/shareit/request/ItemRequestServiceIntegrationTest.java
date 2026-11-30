package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ItemRequestServiceIntegrationTest {

    @Autowired
    private ItemRequestService itemRequestService;

    @Autowired
    private ItemRequestRepository itemRequestRepository;

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserService userService;

    private User requestor;
    private User answerer;

    @BeforeEach
    void setUp() {
        requestor = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Заказчик", uniqueEmail())).getId());
        answerer = userService.getUserOrThrow(
                userService.create(new UserDto(null, "Владелец", uniqueEmail())).getId());
    }

    @Test
    void createShouldPersistRequestWithCreationDate() {
        ItemRequestDto created = itemRequestService.create(requestor.getId(),
                new ItemRequestCreateDto("Нужна дрель"));

        assertEquals("Нужна дрель", created.getDescription());
        assertEquals(0, created.getItems().size());
        assertTrue(itemRequestRepository.findById(created.getId()).isPresent());
        assertTrue(created.getCreated() != null);
    }

    @Test
    void getOwnRequestsShouldReturnOnlyOwnRequestsWithItems() {
        ItemRequestDto first = itemRequestService.create(requestor.getId(),
                new ItemRequestCreateDto("Нужна дрель"));
        itemRequestService.create(requestor.getId(), new ItemRequestCreateDto("Нужна пила"));
        itemRequestService.create(answerer.getId(), new ItemRequestCreateDto("Нужен молоток"));

        itemService.create(answerer.getId(), ItemDto.builder()
                .name("Дрель")
                .description("Мощная")
                .available(true)
                .requestId(first.getId())
                .build());

        List<ItemRequestDto> own = itemRequestService.getOwnRequests(requestor.getId());

        assertEquals(2, own.size());
        ItemRequestDto withItem = own.stream()
                .filter(request -> request.getId().equals(first.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(1, withItem.getItems().size());
        assertEquals("Дрель", withItem.getItems().get(0).getName());
        assertEquals(answerer.getId(), withItem.getItems().get(0).getOwnerId());
    }

    @Test
    void getOtherRequestsShouldExcludeOwnAndRespectPagination() {
        itemRequestService.create(requestor.getId(), new ItemRequestCreateDto("Нужна дрель"));
        itemRequestService.create(answerer.getId(), new ItemRequestCreateDto("Нужна пила"));

        List<ItemRequestDto> other = itemRequestService.getOtherRequests(requestor.getId(), 0, 10);

        assertEquals(1, other.size());
        assertEquals("Нужна пила", other.get(0).getDescription());
        assertTrue(itemRequestService.getOtherRequests(requestor.getId(), 10, 10).isEmpty());
    }

    @Test
    void getByIdShouldReturnRequestWithItemsForAnyUser() {
        ItemRequestDto created = itemRequestService.create(requestor.getId(),
                new ItemRequestCreateDto("Нужна дрель"));
        itemService.create(answerer.getId(), ItemDto.builder()
                .name("Дрель")
                .description("Мощная")
                .available(true)
                .requestId(created.getId())
                .build());

        ItemRequestDto found = itemRequestService.getById(created.getId());

        assertEquals(created.getId(), found.getId());
        assertEquals(1, found.getItems().size());
        assertEquals("Дрель", found.getItems().get(0).getName());
    }

    @Test
    void getByIdShouldThrowForUnknownRequest() {
        assertThrows(NotFoundException.class, () -> itemRequestService.getById(999_999L));
    }

    @Test
    void createShouldValidateDescription() {
        assertThrows(IllegalArgumentException.class,
                () -> itemRequestService.create(requestor.getId(), new ItemRequestCreateDto("  ")));
    }

    private String uniqueEmail() {
        return UUID.randomUUID().toString().replace("-", "") + "@example.org";
    }
}
