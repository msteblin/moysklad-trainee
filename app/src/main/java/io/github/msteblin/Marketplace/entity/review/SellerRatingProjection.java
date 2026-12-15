package io.github.msteblin.Marketplace.entity.review;

public interface SellerRatingProjection {
    Double getAverageRating();

    long getReviewsCount();
}
