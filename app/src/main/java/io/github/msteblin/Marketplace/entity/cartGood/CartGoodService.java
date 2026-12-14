package io.github.msteblin.Marketplace.entity.cartGood;

import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodCreationDTO;
import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodDTO;
import io.github.msteblin.Marketplace.entity.customer.CustomerRepository;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import io.github.msteblin.Marketplace.exception.NotFoundException;
import io.github.msteblin.Marketplace.sharding.ShardContext;
import io.github.msteblin.Marketplace.sharding.ShardResolver;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@Slf4j
@RequiredArgsConstructor
@SuppressWarnings("unused")
public class CartGoodService {
    private final CartGoodRepository cartGoodRepository;
    private final CustomerRepository customerRepository;
    private final SellerRepository sellerRepository;
    private final ShardResolver shardResolver;
    private final TransactionTemplate shardTransactionTemplate;
    private final MeterRegistry meterRegistry;

    private <T> T executeOnShard(UUID customerId, String operation, Supplier<T> action) {
        int shard = shardResolver.resolve(customerId);
        meterRegistry.counter(
                "moysklad-trainee.cart.operation",
                "operation", operation,
                "shard", String.valueOf(shard)
        ).increment();

        ShardContext.setShard(shard);
        try {
            return shardTransactionTemplate.execute(status -> action.get());
        } finally {
            ShardContext.clear();
        }
    }

    private CartGoodDTO _createCartGood(CartGoodCreationDTO dto, CartGoodId id) {
        CartGood savedCartGood = executeOnShard(id.getCustomerId(), "create", () -> {
            CartGood cartGood = new CartGood(
                    id.getCustomerId(),
                    id.getMsGoodId(),
                    dto.sellerId(),
                    dto.quantity()
            );
            CartGood saved = cartGoodRepository.save(cartGood);
            log.debug("Cart good: {}, saved cart good: {}", cartGood, saved);
            return saved;
        });
        log.info("Created cart good, id={}", savedCartGood.getId());
        return CartGoodDTO.fromCartGood(savedCartGood);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "create"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "create"})
    public CartGoodDTO createCartGood(CartGoodCreationDTO dto, UUID customerId, UUID msGoodId) {
        return _createCartGood(dto, new CartGoodId(customerId, msGoodId));
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "create"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "create"})
    public CartGoodDTO createCartGood(CartGoodCreationDTO dto, CartGoodId id) {
        return _createCartGood(dto, id);
    }

    private CartGoodDTO _getCartGood(CartGoodId id) {
        CartGood cartGood = executeOnShard(id.getCustomerId(), "get", () ->
                // TODO: commonize
                cartGoodRepository.findById(id)
                        .orElseThrow(() -> new NotFoundException("cart good id=" + id))
        );
        log.debug("Cart good: {}", cartGood);
        log.info("Returning cart good, id={}", cartGood.getId());
        return CartGoodDTO.fromCartGood(cartGood);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "get"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "get"})
    public CartGoodDTO getCartGood(UUID customerId, UUID msGoodId) {
        return _getCartGood(new CartGoodId(customerId, msGoodId));
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "get"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "create"})
    public CartGoodDTO getCartGood(CartGoodId id) {
        return _getCartGood(id);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "list"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "list"})
    public List<CartGoodDTO> getCustomerCartGoods(UUID customerId) {
        List<CartGood> cartGoods = executeOnShard(
                customerId,
                "list",
                () -> cartGoodRepository.findAllByCustomerId(customerId)
        );
        log.debug("Cart goods: {}", cartGoods);
        log.info("Returning {} cart good(s)", cartGoods.size());
        return cartGoods.stream().map(CartGoodDTO::fromCartGood).toList();
    }

    private void _deleteCartGood(CartGoodId id) {
        log.info("Deleting cart good, id={}", id);
        executeOnShard(id.getCustomerId(), "delete", () -> {
            cartGoodRepository.deleteById(id);
            return null;
        });
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "delete"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "delete"})
    public void deleteCartGood(UUID customerId, UUID msGoodId) {
        _deleteCartGood(new CartGoodId(customerId, msGoodId));
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "delete"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "delete"})
    public void deleteCartGood(CartGoodId id) {
        _deleteCartGood(id);
    }

    // TODO: implement
    private void _processCartGood(CartGoodId id) {
        // TODO: submit an order
        // deleteCartGood(id);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "process"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "process"})
    public void processCartGood(UUID customerId, UUID msGoodId) {
        _processCartGood(new CartGoodId(customerId, msGoodId));
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "process"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "cart_good", "operation", "process"})
    public void processCartGood(CartGoodId id) {
        _processCartGood(id);
    }
}
