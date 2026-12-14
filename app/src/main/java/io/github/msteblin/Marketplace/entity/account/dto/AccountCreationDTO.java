package io.github.msteblin.Marketplace.entity.account.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// DTO для создания аккаунта
public record AccountCreationDTO(
        @NotBlank(message = "login is required")
        @Size(min = 3, max = 50, message = "login must be between 3 and 50 characters long")
        String login,
        @Size(min = 8, message = "password must be at least 8 characters long")
        String password
) {
}
