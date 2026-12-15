package io.github.msteblin.Marketplace.cartGood;

import io.github.msteblin.Marketplace.AbstractIntegrationTest;
import io.github.msteblin.Marketplace.App;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.cartGood.CartGood;
import io.github.msteblin.Marketplace.entity.cartGood.CartGoodRepository;
import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodCreationDTO;
import io.github.msteblin.Marketplace.entity.cartGood.dto.CartGoodDTO;
import io.github.msteblin.Marketplace.entity.customer.Customer;
import io.github.msteblin.Marketplace.entity.customer.CustomerRepository;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import io.github.msteblin.Marketplace.idempotency.CartGoodIdempotencyService;
import io.github.msteblin.Marketplace.sharding.ShardContext;
import io.github.msteblin.Marketplace.sharding.ShardResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
public class CartGoodIdempotencyIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    CartGoodRepository cartGoodRepository;
    @Autowired
    CustomerRepository customerRepository;
    @Autowired
    SellerRepository sellerRepository;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    ShardResolver shardResolver;

    UUID customerId;
    UUID sellerId;
    UUID goodId;
    String key;

    @BeforeEach
    void setup() {
        Account account = accountRepository.save(new Account(UUID.randomUUID().toString(), "hash"));
        Customer customer = customerRepository.save(new Customer(account, "test"));
        Seller seller = sellerRepository.save(new Seller(account, UUID.randomUUID().toString()));
        customerId = customer.getId();
        sellerId = seller.getId();
        goodId = UUID.randomUUID();
        key = UUID.randomUUID().toString();
    }

    @Test
    void firstRequestAddsGoodToCart() throws Exception {
        String body = payload(goodId, sellerId, 2);
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity").value(2));
        assertThat(findCartGoodsOnResolvedShard(customerId)).size().isEqualTo(1);
    }

    @Test
    void repeatIdenticalRequestReturnsCachedResultWithoutDuplicate() throws Exception {
        String body = payload(goodId, sellerId, 1);
        String firstResponse = mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String secondResponse = mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        assertThat(secondResponse).isEqualTo(firstResponse);
        assertThat(findCartGoodsOnResolvedShard(customerId)).size().isEqualTo(1);
    }

    @Test
    void sameKeyWithDifferentQuantityReturnsConflict() throws Exception {
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(goodId, sellerId, 1)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload(goodId, sellerId, 5)))
                .andExpect(status().isConflict());
        assertThat(findCartGoodsOnResolvedShard(customerId)).size().isEqualTo(1);
    }

    @Test
    void missingOrBlankKeyReturnsBadRequest() throws Exception {
        String body = payload(goodId, sellerId, 1);
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", "   ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parallelRequestsCreateOneRecordAtMost() throws Exception {
        String body = payload(goodId, sellerId, 1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Integer> task = () -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/customers/{id}/cart", customerId)
                            .header("Idempotency-Key", key)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andReturn().getResponse().getStatus();
        };

        Future<Integer> f1 = pool.submit(task);
        Future<Integer> f2 = pool.submit(task);
        ready.await();
        start.countDown();

        List<Integer> statuses = List.of(f1.get(10, TimeUnit.SECONDS), f2.get(10, TimeUnit.SECONDS));
        pool.shutdown();
        assertThat(statuses).contains(201);
        assertThat(statuses).allMatch(s -> s == 201 || s == 409 || s == 429);
        assertThat(findCartGoodsOnResolvedShard(customerId)).size().isEqualTo(1);
    }

    @Test
    void newSpringContextReadsPreviouslySavedRedisResult() throws Exception {
        String body = payload(goodId, sellerId, 3);
        mockMvc.perform(post("/customers/{id}/cart", customerId)
                        .header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        try (ConfigurableApplicationContext secondContext = new SpringApplicationBuilder(App.class)
                .run(
                        "--server.port=0",
                        "--spring.flyway.enabled=false",
                        "--spring.data.redis.host=" + REDIS.getHost(),
                        "--spring.data.redis.port=" + REDIS.getMappedPort(REDIS_PORT),
                        "--spring.datasource.url=" + MASTER_DB.getJdbcUrl(),
                        "--spring.datasource.username=" + MASTER_DB.getUsername(),
                        "--spring.datasource.password=" + MASTER_DB.getPassword(),
                        "--spring.datasource.shard-0.url=" + SHARD0_DB.getJdbcUrl(),
                        "--spring.datasource.shard-0.username=" + SHARD0_DB.getUsername(),
                        "--spring.datasource.shard-0.password=" + SHARD0_DB.getPassword(),
                        "--spring.datasource.shard-1.url=" + SHARD1_DB.getJdbcUrl(),
                        "--spring.datasource.shard-1.username=" + SHARD1_DB.getUsername(),
                        "--spring.datasource.shard-1.password=" + SHARD1_DB.getPassword(),
                        "--app.crypto.ms-token-encryption-key=" + TEST_ENCRYPTION_KEY
                )) {
            CartGoodIdempotencyService newService = secondContext.getBean(CartGoodIdempotencyService.class);
            CartGoodCreationDTO request = new CartGoodCreationDTO(sellerId, goodId, 3);
            CartGoodDTO cached = newService.execute(
                    customerId,
                    key,
                    request,
                    () -> {
                        throw new AssertionError("DB should not be called on cache hit");
                    }
            );
            assertThat(cached.quantity()).isEqualTo(3);
            assertThat(cached.msGoodId()).isEqualTo(goodId);
        }
        assertThat(findCartGoodsOnResolvedShard(customerId)).size().isEqualTo(1);
    }

    private String payload(UUID msGoodId, UUID sellerId, int quantity) {
        return objectMapper.writeValueAsString(new CartGoodCreationDTO(sellerId, msGoodId, quantity));
    }

    private List<CartGood> findCartGoodsOnResolvedShard(UUID customerId) {
        ShardContext.setShard(shardResolver.resolve(customerId));
        try {
            return cartGoodRepository.findAllByCustomerId(customerId);
        } finally {
            ShardContext.clear();
        }
    }
}
