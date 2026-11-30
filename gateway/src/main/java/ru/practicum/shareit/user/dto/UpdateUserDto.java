package ru.practicum.shareit.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserDto {

    @Size(max = 255, message = "Имя не должно превышать 255 символов")
    @Pattern(regexp = ".*\\S.*", message = "Имя не должно быть пустым")
    private String name;

    @Email(message = "Некорректный формат email")
    @Size(max = 512, message = "Email не должен превышать 512 символов")
    private String email;
}
