package io.github.msteblin.Marketplace.entity.review;

import io.github.msteblin.Marketplace.entity.customer.Customer;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "reviews")
@Getter
@Setter
@ToString
@NoArgsConstructor(force = true)
@RequiredArgsConstructor
@AllArgsConstructor
@SuppressWarnings("unused")
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "seller_id")
    @ToString.Exclude
    @NonNull
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "customer_id")
    @ToString.Exclude
    @NonNull
    private Customer customer;

    @Column(name = "ms_good_id", nullable = false)
    @NonNull
    private UUID msGoodId;

    @Column(name = "rating", nullable = false)
    @NonNull
    private Short rating;

    @Column(name = "body")
    private String body;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public Review(
            @NonNull Seller seller,
            @NonNull Customer customer,
            @NonNull UUID msGoodId,
            @NonNull Short rating,
            String body
    ) {
        this.seller = seller;
        this.customer = customer;
        this.msGoodId = msGoodId;
        this.rating = rating;
        this.body = body;
    }
}