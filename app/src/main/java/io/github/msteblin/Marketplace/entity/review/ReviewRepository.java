package io.github.msteblin.Marketplace.entity.review;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReviewRepository extends JpaRepository<Review, UUID> {
    List<Review> findAllBySellerId(UUID sellerId);

    @Query("""
            SELECT AVG(r.rating) AS averageRating, COUNT(r) AS reviewsCount
            FROM Review r
            WHERE r.seller.id = :sellerId
            """)
    SellerRatingProjection getSellerRatingStats(@Param("sellerId") UUID sellerId);
}
