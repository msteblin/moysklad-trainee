package io.github.msteblin.Marketplace.seller;

import io.github.msteblin.Marketplace.AbstractIntegrationTest;
import io.github.msteblin.Marketplace.crypto.TokenCryptoService;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import io.github.msteblin.Marketplace.entity.seller.SellerService;
import io.github.msteblin.Marketplace.entity.seller.dto.SellerCreationDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
@SuppressWarnings("unused")
public class SellerServiceIntegrationTest extends AbstractIntegrationTest {
    @Autowired
    SellerRepository sellerRepository;
    @Autowired
    AccountRepository accountRepository;
    @Autowired
    SellerService sellerService;
    @Autowired
    TokenCryptoService tokenCryptoService;

    String token;

    @BeforeEach
    void setup() {
        accountRepository.deleteAll();
        token = "token";
    }

    @Test
    public void createSeller() {
        Account account = new Account();
        account.setLogin("test");
        account.setHash("test");
        Account savedAccount = accountRepository.saveAndFlush(account);

        sellerService.createSeller(new SellerCreationDTO(savedAccount.getId(), token));

        List<Seller> sellers = sellerRepository.findAll();
        assertThat(sellers).hasSize(1);

        Seller seller = sellers.getFirst();
        assertThat(seller.getId()).isNotNull();
        assertThat(seller.getAccount().getId()).isEqualTo(savedAccount.getId());
        assertThat(seller.getMsToken()).isNotEqualTo(token);
        assertThat(tokenCryptoService.decrypt(seller.getMsToken())).isEqualTo(token);
    }
}
