package io.github.msteblin.Marketplace.entity.cartGood.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

// DTO для добавления товара в корзину
// customerId находится в эндпоинте
public record CartGoodCreationDTO(
        @NotNull(message = "sellerId is required")
        UUID sellerId,
        @NotNull(message = "msGoodId is required")
        UUID msGoodId,
        @Positive(message = "quantity must be larger than 0")
        int quantity
) {
}
