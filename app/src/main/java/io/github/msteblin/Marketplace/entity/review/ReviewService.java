package io.github.msteblin.Marketplace.entity.review;

import io.github.msteblin.Marketplace.entity.customer.Customer;
import io.github.msteblin.Marketplace.entity.customer.CustomerRepository;
import io.github.msteblin.Marketplace.entity.review.dto.ReviewCreationDTO;
import io.github.msteblin.Marketplace.entity.review.dto.ReviewDTO;
import io.github.msteblin.Marketplace.entity.review.dto.SellerRatingDTO;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import io.github.msteblin.Marketplace.exception.NotFoundException;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ReviewService {
    private final ReviewRepository reviewRepository;
    private final SellerRepository sellerRepository;
    private final CustomerRepository customerRepository;

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "create"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "create"})
    @Transactional
    public ReviewDTO createReview(ReviewCreationDTO dto) {
        Seller seller = sellerRepository.findById(dto.sellerId())
                .orElseThrow(() -> new NotFoundException("Seller not found: " + dto.sellerId()));
        Customer customer = customerRepository.findById(dto.customerId())
                .orElseThrow(() -> new NotFoundException("Customer not found: " + dto.customerId()));
        Review review = new Review(
                seller,
                customer,
                dto.msGoodId(),
                dto.rating(),
                dto.body()
        );
        Review saved = reviewRepository.saveAndFlush(review);
        return ReviewDTO.fromReview(saved);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "get"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "get"})
    @Transactional(readOnly = true)
    public ReviewDTO getReview(UUID id) {
        Review review = reviewRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Review not found: " + id));
        return ReviewDTO.fromReview(review);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "getFromSeller"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "getFromSeller"})
    @Transactional(readOnly = true)
    public List<ReviewDTO> getSellerReviews(UUID sellerId) {
        if (!sellerRepository.existsById(sellerId)) {
            throw new NotFoundException("Seller not found: " + sellerId);
        }
        return reviewRepository.findAllBySellerId(sellerId).stream()
                .map(ReviewDTO::fromReview)
                .toList();
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "getSellerRating"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "getSellerRating"})
    @Transactional(readOnly = true)
    public SellerRatingDTO getSellerRating(UUID sellerId) {
        if (!sellerRepository.existsById(sellerId)) {
            throw new NotFoundException("Seller not found: " + sellerId);
        }
        SellerRatingProjection stats = reviewRepository.getSellerRatingStats(sellerId);
        BigDecimal averageRating = stats.getAverageRating() == null
                ? null
                : BigDecimal.valueOf(stats.getAverageRating())
                .setScale(2, RoundingMode.HALF_UP);
        return new SellerRatingDTO(sellerId, averageRating, stats.getReviewsCount());
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "delete"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "review", "operation", "delete"})
    @Transactional
    public void deleteReview(UUID id) {
        if (!reviewRepository.existsById(id)) {
            throw new NotFoundException("Review not found: " + id);
        }
        reviewRepository.deleteById(id);
    }
}
