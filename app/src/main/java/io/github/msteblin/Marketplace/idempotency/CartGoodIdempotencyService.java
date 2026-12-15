package io.github.msteblin.Marketplace.idempotency;

import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodCreationDTO;
import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodDTO;
import io.github.msteblin.Marketplace.exception.BadRequestException;
import io.github.msteblin.Marketplace.exception.IdempotencyException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
@Slf4j
public class CartGoodIdempotencyService {
    private static final String OPERATION = "add-good-to-cart";
    private static final Duration PROCESSING_TTL = Duration.ofSeconds(30);
    private static final Duration COMPLETED_TTL = Duration.ofHours(24);
    @SuppressWarnings("unused")
    private final ObjectMapper objectMapper;
    @Autowired
    @SuppressWarnings("unused")
    private RedisTemplate<String, CartGoodIdempotency> redisTemplate;

    public CartGoodDTO execute(
            UUID customerId,
            String idempotencyKey,
            CartGoodCreationDTO request,
            Supplier<CartGoodDTO> dbOperation
    ) throws NoSuchAlgorithmException {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Invalid idempotency key");
        }
        String redisKey = "idempotency:" + OPERATION + ":" + customerId + ":" + idempotencyKey.trim();
        String hash = hashRequest(customerId, request);
        log.debug("Hash: {}", hash);
        CartGoodIdempotency processing = new CartGoodIdempotency(hash, CartGoodStatus.PROCESSING, null);
        Boolean processingResult = redisTemplate.opsForValue().setIfAbsent(redisKey, processing, PROCESSING_TTL);
        if (!processingResult) {
            return handleExisting(redisKey, hash);
        }

        CartGoodDTO response;
        try {
            response = dbOperation.get();
        } catch (RuntimeException e) {
            redisTemplate.delete(redisKey);
            throw e;
        }
        CartGoodIdempotency completed = new CartGoodIdempotency(hash, CartGoodStatus.COMPLETED, response);
        redisTemplate.opsForValue().set(redisKey, completed, COMPLETED_TTL);
        return response;
    }

    private String hashRequest(UUID customerId, CartGoodCreationDTO request) throws NoSuchAlgorithmException {
        String asJson = objectMapper.writeValueAsString(request);
        String withCustomerId = String.join(" ", customerId.toString(), asJson);
        log.debug("Normalized request: {}", withCustomerId);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(withCustomerId.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    private CartGoodDTO handleExisting(String redisKey, String requestHash) {
        CartGoodIdempotency existing = redisTemplate.opsForValue().get(redisKey);
        assert existing != null;
        if (!requestHash.equals(existing.requestHash())) {
            throw new IdempotencyException("Idempotency conflict");
        }
        if (existing.status() == CartGoodStatus.PROCESSING) {
            throw new IdempotencyException("Request with this Idempotency-Key is already being processed");
        }
        return existing.response();
    }
}
