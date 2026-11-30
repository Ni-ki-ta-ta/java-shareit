package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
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
class ItemRequestServiceImplTest {

    @Mock
    private ItemRequestRepository itemRequestRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserService userService;
    @InjectMocks
    private ItemRequestServiceImpl itemRequestService;

    private User requestor;
    private User answerer;
    private ItemRequest request;

    @BeforeEach
    void setUp() {
        requestor = User.builder().id(1L).name("Иван").email("ivan@mail.ru").build();
        answerer = User.builder().id(2L).name("Пётр").email("petr@mail.ru").build();
        request = ItemRequest.builder().id(5L).description("Нужна дрель")
                .requestor(requestor).created(LocalDateTime.now()).build();
    }

    @Test
    void createShouldSaveRequestWithoutItems() {
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);
        when(itemRequestRepository.save(any(ItemRequest.class))).thenAnswer(invocation -> {
            ItemRequest saved = invocation.getArgument(0);
            saved.setId(5L);
            return saved;
        });

        ItemRequestDto result = itemRequestService.create(1L, new ItemRequestCreateDto("Нужна дрель"));

        assertEquals(5L, result.getId());
        assertEquals("Нужна дрель", result.getDescription());
        assertEquals(0, result.getItems().size());
        verify(itemRequestRepository).save(any(ItemRequest.class));
    }

    @Test
    void createShouldRejectBlankDescription() {
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);

        assertThrows(IllegalArgumentException.class,
                () -> itemRequestService.create(1L, new ItemRequestCreateDto("  ")));
        assertThrows(IllegalArgumentException.class,
                () -> itemRequestService.create(1L, new ItemRequestCreateDto(null)));
        verify(itemRequestRepository, never()).save(any());
    }

    @Test
    void createShouldThrowForUnknownUser() {
        when(userService.getUserOrThrow(404L)).thenThrow(new NotFoundException("not found"));

        assertThrows(NotFoundException.class,
                () -> itemRequestService.create(404L, new ItemRequestCreateDto("Нужна дрель")));
        verifyNoInteractions(itemRequestRepository);
    }

    @Test
    void getOwnRequestsShouldReturnEmptyListWhenThereAreNoRequests() {
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);
        when(itemRequestRepository.findAllByRequestor_IdOrderByCreatedDesc(1L)).thenReturn(List.of());

        assertTrue(itemRequestService.getOwnRequests(1L).isEmpty());
        verifyNoInteractions(itemRepository);
    }

    @Test
    void getOwnRequestsShouldReturnRequestsWithItems() {
        Item item = item(10L, "Дрель", request);
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);
        when(itemRequestRepository.findAllByRequestor_IdOrderByCreatedDesc(1L)).thenReturn(List.of(request));
        when(itemRepository.findByRequest_IdIn(List.of(5L))).thenReturn(List.of(item));

        List<ItemRequestDto> result = itemRequestService.getOwnRequests(1L);

        assertEquals(1, result.size());
        assertEquals(1, result.get(0).getItems().size());
        assertEquals("Дрель", result.get(0).getItems().get(0).getName());
        assertEquals(2L, result.get(0).getItems().get(0).getOwnerId());
    }

    @Test
    void getOtherRequestsShouldReturnEmptyListWhenThereAreNoRequests() {
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);
        when(itemRequestRepository.findAllByRequestor_IdNot(eq(1L), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of()));

        assertTrue(itemRequestService.getOtherRequests(1L, 0, 10).isEmpty());
        verifyNoInteractions(itemRepository);
    }

    @Test
    void getOtherRequestsShouldApplyPaginationWithNewestSort() {
        Item item = item(10L, "Дрель", request);
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);
        when(itemRequestRepository.findAllByRequestor_IdNot(eq(1L), any(PageRequest.class)))
                .thenReturn(new PageImpl<>(List.of(request)));
        when(itemRepository.findByRequest_IdIn(List.of(5L))).thenReturn(List.of(item));

        List<ItemRequestDto> result = itemRequestService.getOtherRequests(1L, 10, 5);

        assertEquals(1, result.size());
        verify(itemRequestRepository).findAllByRequestor_IdNot(
                1L, PageRequest.of(2, 5, Sort.by(Sort.Direction.DESC, "created")));
    }

    @Test
    void getOtherRequestsShouldRejectInvalidPagination() {
        when(userService.getUserOrThrow(1L)).thenReturn(requestor);

        assertThrows(IllegalArgumentException.class,
                () -> itemRequestService.getOtherRequests(1L, -1, 10));
        verifyNoInteractions(itemRequestRepository);
    }

    @Test
    void getByIdShouldReturnRequestWithItems() {
        Item item = item(10L, "Дрель", request);
        when(itemRequestRepository.findById(5L)).thenReturn(Optional.of(request));
        when(itemRepository.findByRequest_IdIn(List.of(5L))).thenReturn(List.of(item));

        ItemRequestDto result = itemRequestService.getById(5L);

        assertEquals(5L, result.getId());
        assertEquals("Дрель", result.getItems().get(0).getName());
    }

    @Test
    void getByIdShouldThrowWhenRequestDoesNotExist() {
        when(itemRequestRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> itemRequestService.getById(404L));
        verifyNoInteractions(itemRepository);
    }

    private Item item(Long id, String name, ItemRequest linkedRequest) {
        return Item.builder()
                .id(id)
                .name(name)
                .description("Описание")
                .available(true)
                .owner(answerer)
                .request(linkedRequest)
                .build();
    }
}
