package io.github.msteblin.Marketplace.entity.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReviewCreationDTO(
        @NotNull(message = "sellerId is required")
        UUID sellerId,
        @NotNull(message = "customerId is required")
        UUID customerId,
        @NotNull(message = "msGoodId is required")
        UUID msGoodId,
        @NotNull(message = "rating is required")
        @Min(value = 1, message = "rating must be at least 1")
        @Max(value = 5, message = "rating must be at most 5")
        Short rating,
        @Size(max = 2000, message = "body must not exceed 2000 characters")
        String body
) {
}
