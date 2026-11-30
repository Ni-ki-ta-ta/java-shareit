package ru.practicum.shareit.item.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemDto {

    private Long id;

    @NotBlank(message = "Название вещи не должно быть пустым")
    @Size(max = 255, message = "Название вещи не должно превышать 255 символов")
    private String name;

    @NotBlank(message = "Описание вещи не должно быть пустым")
    @Size(max = 1024, message = "Описание вещи не должно превышать 1024 символов")
    private String description;

    @NotNull(message = "Необходимо указать доступность вещи")
    private Boolean available;

    @Positive(message = "Идентификатор запроса должен быть положительным")
    private Long requestId;
}
