package io.github.msteblin.Marketplace.entity.review.dto;

import io.github.msteblin.Marketplace.entity.review.Review;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReviewDTO(
        UUID id,
        UUID sellerId,
        UUID customerId,
        UUID msGoodId,
        Short rating,
        String body,
        OffsetDateTime createdAt
) {
    public static ReviewDTO fromReview(Review review) {
        return new ReviewDTO(
                review.getId(),
                review.getSeller().getId(),
                review.getCustomer().getId(),
                review.getMsGoodId(),
                review.getRating(),
                review.getBody(),
                review.getCreatedAt()
        );
    }
}
