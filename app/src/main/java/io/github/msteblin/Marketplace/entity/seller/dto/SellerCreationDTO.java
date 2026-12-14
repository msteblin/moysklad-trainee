package io.github.msteblin.Marketplace.entity.seller.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

// DTO для создания продавца
public record SellerCreationDTO(
        @NotNull(message = "accountId is required")
        UUID accountId,
        @NotBlank(message = "msToken is required")
        String msToken
) {
}
