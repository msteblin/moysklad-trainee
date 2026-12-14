package io.github.msteblin.Marketplace.entity.cartGood;

import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodCreationDTO;
import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodDTO;
import io.github.msteblin.Marketplace.idempotency.CartGoodIdempotencyService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/customers/{customerId}/cart")
@SuppressWarnings("unused")
public class CartGoodController {
    @Autowired
    private CartGoodService cartGoodService;

    @Autowired
    private CartGoodIdempotencyService cartGoodIdempotencyService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartGoodDTO createCartGood(
            @Valid @RequestBody CartGoodCreationDTO cartGood,
            @PathVariable("customerId") UUID customerId,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey
    ) {
        CartGoodDTO response = null;
        try {
            response = cartGoodIdempotencyService.execute(
                    customerId,
                    idempotencyKey,
                    cartGood,
                    () -> cartGoodService.createCartGood(cartGood, customerId, cartGood.msGoodId())
            );
        } catch (NoSuchAlgorithmException _) {} // shouldn't happen
        assert response != null;
        return response;
    }

    @GetMapping("/{goodId}")
    public CartGoodDTO getCartGood(
            @PathVariable("customerId") UUID customerId,
            @PathVariable("goodId") UUID goodId
    ) {
        return cartGoodService.getCartGood(customerId, goodId);
    }

    @GetMapping
    public List<CartGoodDTO> getCustomerCartGoods(
            @PathVariable("customerId") UUID customerId
    ) {
        return cartGoodService.getCustomerCartGoods(customerId);
    }

    @DeleteMapping("/{goodId}")
    public void deleteCustomer(
            @PathVariable("customerId") UUID customerId,
            @PathVariable("goodId") UUID goodId
    ) {
        cartGoodService.deleteCartGood(customerId, goodId);
    }

    @PostMapping("/{goodId}")
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    // @ResponseStatus(HttpStatus.CREATED)
    public void processCartGood(
            @PathVariable("customerId") UUID customerId,
            @PathVariable("goodId") UUID goodId
    ) {
        cartGoodService.processCartGood(customerId, goodId);
    }
}
