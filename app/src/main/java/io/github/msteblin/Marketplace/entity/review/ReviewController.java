package io.github.msteblin.Marketplace.entity.review;

import io.github.msteblin.Marketplace.entity.review.dto.ReviewCreationDTO;
import io.github.msteblin.Marketplace.entity.review.dto.ReviewDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ReviewController {
    private final ReviewService reviewService;

    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDTO createReview(@Valid @RequestBody ReviewCreationDTO dto) {
        return reviewService.createReview(dto);
    }

    @GetMapping("/reviews/{id}")
    public ReviewDTO getReview(@PathVariable UUID id) {
        return reviewService.getReview(id);
    }

    @GetMapping("/sellers/{sellerId}/reviews")
    public List<ReviewDTO> getSellerReviews(@PathVariable UUID sellerId) {
        return reviewService.getSellerReviews(sellerId);
    }

    @DeleteMapping("/reviews/{id}")
    public void deleteReview(@PathVariable UUID id) {
        reviewService.deleteReview(id);
    }
}
