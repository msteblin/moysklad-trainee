package io.github.msteblin.Marketplace.entity.review.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SellerRatingDTO(
        UUID sellerId,
        BigDecimal averageRating,
        long reviewsCount
) {
}
