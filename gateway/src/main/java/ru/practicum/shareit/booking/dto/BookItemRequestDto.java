package ru.practicum.shareit.booking.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class BookItemRequestDto {

    @NotNull(message = "Необходимо указать id вещи")
    @Positive(message = "Идентификатор вещи должен быть положительным")
    private Long itemId;

    // Проверка "не в прошлом" выполняется с точностью до секунды в контроллере:
    // клиенты передают время без миллисекунд, поэтому запрос, созданный в текущей секунде,
    // не должен считаться устаревшим.
    @NotNull(message = "Необходимо указать дату начала бронирования")
    private LocalDateTime start;

    @NotNull(message = "Необходимо указать дату окончания бронирования")
    @Future(message = "Дата окончания бронирования должна быть в будущем")
    private LocalDateTime end;
}
