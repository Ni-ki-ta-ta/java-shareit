package ru.practicum.shareit.booking;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.dto.BookingBookerDto;
import ru.practicum.shareit.booking.dto.BookingCreateDto;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.booking.dto.BookingItemDto;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.util.PageRequestUtils;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final Sort NEWEST = Sort.by(Sort.Direction.DESC, "start");

    private final BookingRepository bookingRepository;
    private final ItemRepository itemRepository;
    private final UserService userService;

    @Override
    @Transactional
    public BookingDto create(Long userId, BookingCreateDto dto) {
        log.info("Создание бронирования пользователем id={}", userId);

        User booker = userService.getUserOrThrow(userId);
        Item item = itemRepository.findById(dto.getItemId())
                .orElseThrow(() -> new NotFoundException("Вещь с id=" + dto.getItemId() + " не найдена"));

        if (item.getOwner().getId().equals(userId)) {
            throw new IllegalArgumentException("Нельзя бронировать собственную вещь");
        }

        if (!item.isAvailable()) {
            throw new IllegalArgumentException("Вещь недоступна для бронирования");
        }

        validatePeriod(dto);

        Booking booking = Booking.builder()
                .start(dto.getStart())
                .end(dto.getEnd())
                .item(item)
                .booker(booker)
                .status(Booking.Status.WAITING)
                .build();

        Booking saved = bookingRepository.save(booking);
        log.info("Бронирование создано: id={}", saved.getId());
        return toDto(saved);
    }

    @Override
    @Transactional
    public BookingDto approve(Long userId, Long bookingId, boolean approved) {
        log.info("Подтверждение бронирования id={} пользователем id={}", bookingId, userId);

        Booking booking = getBooking(bookingId);

        if (!booking.getItem().getOwner().getId().equals(userId)) {
            throw new ForbiddenException("Подтвердить бронирование может только владелец вещи");
        }

        if (booking.getStatus() != Booking.Status.WAITING) {
            throw new IllegalArgumentException("Можно изменить только ожидающее бронирование");
        }

        booking.setStatus(approved ? Booking.Status.APPROVED : Booking.Status.REJECTED);
        return toDto(bookingRepository.save(booking));
    }

    @Override
    public BookingDto getById(Long userId, Long bookingId) {
        log.info("Получение бронирования id={} пользователем id={}", bookingId, userId);

        Booking booking = getBooking(bookingId);

        if (!booking.getBooker().getId().equals(userId)
                && !booking.getItem().getOwner().getId().equals(userId)) {
            throw new NotFoundException(
                    "Просматривать бронирование могут только его автор и владелец вещи");
        }

        return toDto(booking);
    }

    @Override
    public List<BookingDto> getByBooker(Long userId, BookingState state, int from, int size) {
        log.info("Получение бронирований пользователя id={} со статусом {}", userId, state);

        userService.getUserOrThrow(userId);
        List<BookingDto> bookings = select(bookingRepository.findByBooker_Id(userId, NEWEST), state);

        return PageRequestUtils.slice(bookings, from, size);
    }

    @Override
    public List<BookingDto> getByOwner(Long userId, BookingState state, int from, int size) {
        log.info("Получение бронирований владельца id={} со статусом {}", userId, state);

        userService.getUserOrThrow(userId);
        List<BookingDto> bookings = select(bookingRepository.findByItem_Owner_Id(userId, NEWEST), state);

        return PageRequestUtils.slice(bookings, from, size);
    }

    private List<BookingDto> select(List<Booking> all, BookingState state) {
        LocalDateTime now = LocalDateTime.now();

        return all.stream()
                .filter(booking -> matches(booking, state, now))
                .map(this::toDto)
                .toList();
    }

    private boolean matches(Booking booking, BookingState state, LocalDateTime now) {
        return switch (state) {
            case ALL -> true;
            case CURRENT -> !booking.getStart().isAfter(now) && !booking.getEnd().isBefore(now);
            case PAST -> booking.getEnd().isBefore(now);
            case FUTURE -> booking.getStart().isAfter(now);
            case WAITING -> booking.getStatus() == Booking.Status.WAITING;
            case REJECTED -> booking.getStatus() == Booking.Status.REJECTED;
        };
    }

    private void validatePeriod(BookingCreateDto dto) {
        LocalDateTime now = LocalDateTime.now().withNano(0);

        if (dto.getStart() == null || dto.getEnd() == null) {
            throw new IllegalArgumentException("Необходимо указать даты начала и окончания бронирования");
        }

        if (dto.getStart().isBefore(now)) {
            throw new IllegalArgumentException("Дата начала бронирования должна быть в будущем");
        }

        if (!dto.getEnd().isAfter(dto.getStart())) {
            throw new IllegalArgumentException("Дата окончания должна быть позже даты начала");
        }
    }

    private Booking getBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Бронирование с id=" + id + " не найдено"));
    }

    private BookingDto toDto(Booking booking) {
        return BookingDto.builder()
                .id(booking.getId())
                .start(booking.getStart())
                .end(booking.getEnd())
                .item(new BookingItemDto(booking.getItem().getId(), booking.getItem().getName()))
                .booker(new BookingBookerDto(booking.getBooker().getId(), booking.getBooker().getName()))
                .status(booking.getStatus().name())
                .build();
    }
}
