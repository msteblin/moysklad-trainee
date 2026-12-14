package io.github.msteblin.Marketplace.entity.customer.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerUpdateDTO(
        @NotBlank(message = "name must not be blank") String name
) {
}
