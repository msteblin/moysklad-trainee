package io.github.msteblin.Marketplace.review;

import io.github.msteblin.Marketplace.AbstractIntegrationTest;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.customer.Customer;
import io.github.msteblin.Marketplace.entity.customer.CustomerRepository;
import io.github.msteblin.Marketplace.entity.review.Review;
import io.github.msteblin.Marketplace.entity.review.ReviewRepository;
import io.github.msteblin.Marketplace.entity.review.dto.ReviewCreationDTO;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class ReviewIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    SellerRepository sellerRepository;
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    ReviewRepository reviewRepository;

    Seller seller;
    Customer customer;
    UUID goodId;

    @BeforeEach
    void setup() {
        accountRepository.deleteAll();
        Account sellerAccount = accountRepository.save(new Account("seller-" + UUID.randomUUID(), "hash"));
        seller = sellerRepository.save(new Seller(sellerAccount, "token-" + UUID.randomUUID()));
        Account customerAccount = accountRepository.save(new Account("customer-" + UUID.randomUUID(), "hash"));
        customer = customerRepository.save(new Customer(customerAccount, "Иван"));
        goodId = UUID.randomUUID();
    }

    @Test
    void createsAndReadsReview() throws Exception {
        ReviewCreationDTO request = new ReviewCreationDTO(
                seller.getId(), customer.getId(), goodId, (short) 5, "Товар"
        );
        String responseBody = mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.sellerId").value(seller.getId().toString()))
                .andExpect(jsonPath("$.customerId").value(customer.getId().toString()))
                .andExpect(jsonPath("$.msGoodId").value(goodId.toString()))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.body").value("Товар"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.seller").doesNotExist())
                .andExpect(jsonPath("$.customer").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String createdId = objectMapper.readTree(responseBody).get("id").asText();
        mockMvc.perform(get("/reviews/{id}", createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(createdId))
                .andExpect(jsonPath("$.rating").value(5))
                .andExpect(jsonPath("$.body").value("Товар"));
    }

    @Test
    void createsReviewWithoutOptionalBody() throws Exception {
        ReviewCreationDTO request = new ReviewCreationDTO(
                seller.getId(), customer.getId(), goodId, (short) 4, null
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(4))
                .andExpect(jsonPath("$.body").value(nullValue()));
    }

    @Test
    void rejectsInvalidRatingAndTooLongBody() throws Exception {
        ReviewCreationDTO lowRating = new ReviewCreationDTO(
                seller.getId(), customer.getId(), goodId, (short) 0, "ok"
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(lowRating)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("rating"));
        ReviewCreationDTO highRating = new ReviewCreationDTO(
                seller.getId(), customer.getId(), goodId, (short) 6, "ok"
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(highRating)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("rating"));
        ReviewCreationDTO tooLongBody = new ReviewCreationDTO(
                seller.getId(), customer.getId(), goodId, (short) 5, "a".repeat(2001)
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tooLongBody)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("body"));
    }

    @Test
    void returnsNotFoundWhenSellerOrCustomerDoesNotExist() throws Exception {
        ReviewCreationDTO unknownSeller = new ReviewCreationDTO(
                UUID.randomUUID(), customer.getId(), goodId, (short) 5, "ok"
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknownSeller)))
                .andExpect(status().isNotFound());
        ReviewCreationDTO unknownCustomer = new ReviewCreationDTO(
                seller.getId(), UUID.randomUUID(), goodId, (short) 5, "ok"
        );
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(unknownCustomer)))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsReviewsForSellerOnly() throws Exception {
        Account otherSellerAccount = accountRepository.save(new Account(UUID.randomUUID().toString(), "hash"));
        Seller otherSeller = sellerRepository.save(new Seller(otherSellerAccount, UUID.randomUUID().toString()));
        reviewRepository.save(new Review(seller, customer, goodId, (short) 5, "Первый"));
        reviewRepository.save(new Review(seller, customer, UUID.randomUUID(), (short) 3, "Второй"));
        reviewRepository.save(new Review(otherSeller, customer, goodId, (short) 1, "Чужой"));
        mockMvc.perform(get("/sellers/{sellerId}/reviews", seller.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].sellerId").value(seller.getId().toString()))
                .andExpect(jsonPath("$[1].sellerId").value(seller.getId().toString()));
        mockMvc.perform(get("/sellers/{sellerId}/reviews", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesReviewAndReturnsNotFoundAfterwards() throws Exception {
        Review saved = reviewRepository.save(new Review(seller, customer, goodId, (short) 4, "Удалить"));
        mockMvc.perform(delete("/reviews/{id}", saved.getId()))
                .andExpect(status().isOk());
        assertThat(reviewRepository.findById(saved.getId())).isEmpty();
        mockMvc.perform(get("/reviews/{id}", saved.getId()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/reviews/{id}", saved.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void returnsZeroCountAndNullAverageWhenSellerHasNoReviews() throws Exception {
        mockMvc.perform(get("/sellers/{sellerId}/rating", seller.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerId").value(seller.getId().toString()))
                .andExpect(jsonPath("$.averageRating").value(nullValue()))
                .andExpect(jsonPath("$.reviewsCount").value(0));
    }

    @Test
    void returnsExactRatingForSingleReview() throws Exception {
        reviewRepository.save(new Review(seller, customer, goodId, (short) 4, "Хорошо"));
        mockMvc.perform(get("/sellers/{sellerId}/rating", seller.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerId").value(seller.getId().toString()))
                .andExpect(jsonPath("$.averageRating").value(4.0))
                .andExpect(jsonPath("$.reviewsCount").value(1));
    }

    @Test
    void returnsRoundedAverageForMultipleReviewsIgnoringOtherSellers() throws Exception {
        Account otherSellerAccount = accountRepository.save(new Account("seller2-" + UUID.randomUUID(), "hash"));
        Seller otherSeller = sellerRepository.save(new Seller(otherSellerAccount, "token2-" + UUID.randomUUID()));
        reviewRepository.save(new Review(seller, customer, goodId, (short) 5, "Отлично"));
        reviewRepository.save(new Review(seller, customer, UUID.randomUUID(), (short) 5, "Супер"));
        reviewRepository.save(new Review(seller, customer, UUID.randomUUID(), (short) 4, "Норм"));
        reviewRepository.save(new Review(otherSeller, customer, goodId, (short) 1, "Чужой"));
        mockMvc.perform(get("/sellers/{sellerId}/rating", seller.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerId").value(seller.getId().toString()))
                .andExpect(jsonPath("$.averageRating").value(4.67))
                .andExpect(jsonPath("$.reviewsCount").value(3));
    }

    @Test
    void returnsNotFoundForNonExistentSellerRating() throws Exception {
        mockMvc.perform(get("/sellers/{sellerId}/rating", UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
