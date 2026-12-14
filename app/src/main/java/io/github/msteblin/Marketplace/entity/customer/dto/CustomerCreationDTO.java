package io.github.msteblin.Marketplace.entity.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// DTO для создания покупателя
public record CustomerCreationDTO(
        @NotNull(message = "accountId is required")
        UUID accountId,
        @NotBlank(message = "name is required")
        String name
) {
}
