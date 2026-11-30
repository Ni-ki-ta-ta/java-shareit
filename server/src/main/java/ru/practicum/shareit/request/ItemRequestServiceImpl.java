package ru.practicum.shareit.request;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.dto.ItemRequestCreateDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.util.PageRequestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemRequestServiceImpl implements ItemRequestService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "created");

    private final ItemRequestRepository itemRequestRepository;
    private final ItemRepository itemRepository;
    private final UserService userService;

    @Override
    @Transactional
    public ItemRequestDto create(Long userId, ItemRequestCreateDto dto) {
        log.info("Создание запроса вещи пользователем id={}", userId);

        User requestor = userService.getUserOrThrow(userId);

        if (dto.getDescription() == null || dto.getDescription().isBlank()) {
            throw new IllegalArgumentException("Описание запроса не должно быть пустым");
        }

        ItemRequest saved = itemRequestRepository.save(ItemRequest.builder()
                .description(dto.getDescription())
                .requestor(requestor)
                .created(LocalDateTime.now())
                .build());

        log.info("Запрос вещи создан: id={}", saved.getId());
        return ItemRequestMapper.toItemRequestDto(saved, List.of());
    }

    @Override
    public List<ItemRequestDto> getOwnRequests(Long userId) {
        log.info("Получение запросов пользователя id={}", userId);

        userService.getUserOrThrow(userId);
        List<ItemRequest> requests =
                itemRequestRepository.findAllByRequestor_IdOrderByCreatedDesc(userId);

        return toDtos(requests);
    }

    @Override
    public List<ItemRequestDto> getOtherRequests(Long userId, int from, int size) {
        log.info("Получение запросов других пользователей для id={}", userId);

        userService.getUserOrThrow(userId);
        PageRequest pageRequest = PageRequestUtils.of(from, size);
        List<ItemRequest> requests = itemRequestRepository
                .findAllByRequestor_IdNot(userId, pageRequest.withSort(NEWEST))
                .getContent();

        return toDtos(requests);
    }

    @Override
    public ItemRequestDto getById(Long requestId) {
        log.info("Получение запроса вещи id={}", requestId);

        ItemRequest request = itemRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException(
                        "Запрос вещи с id=" + requestId + " не найден"));

        List<Item> items = itemRepository.findByRequest_IdIn(List.of(requestId));
        return ItemRequestMapper.toItemRequestDto(request, items);
    }

    private List<ItemRequestDto> toDtos(List<ItemRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }

        List<Long> requestIds = requests.stream()
                .map(ItemRequest::getId)
                .toList();

        Map<Long, List<Item>> itemsByRequest = itemRepository.findByRequest_IdIn(requestIds).stream()
                .collect(Collectors.groupingBy(item -> item.getRequest().getId()));

        return requests.stream()
                .map(request -> ItemRequestMapper.toItemRequestDto(
                        request,
                        itemsByRequest.getOrDefault(request.getId(), List.of())))
                .toList();
    }
}
