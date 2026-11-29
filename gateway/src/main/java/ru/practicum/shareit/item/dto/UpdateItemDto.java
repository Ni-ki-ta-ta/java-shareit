package ru.practicum.shareit.item.dto;

import jakarta.validation.constraints.Pattern;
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
public class UpdateItemDto {

    @Size(max = 255, message = "Название вещи не должно превышать 255 символов")
    @Pattern(regexp = ".*\\S.*", message = "Название вещи не должно быть пустым")
    private String name;

    @Size(max = 1024, message = "Описание вещи не должно превышать 1024 символов")
    @Pattern(regexp = ".*\\S.*", message = "Описание вещи не должно быть пустым")
    private String description;

    private Boolean available;

    @Positive(message = "Идентификатор запроса должен быть положительным")
    private Long requestId;
}
