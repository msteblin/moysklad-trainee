package io.github.msteblin.Marketplace.seller;

import io.github.msteblin.Marketplace.crypto.TokenCryptoService;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.seller.Seller;
import io.github.msteblin.Marketplace.entity.seller.SellerRepository;
import io.github.msteblin.Marketplace.entity.seller.SellerService;
import io.github.msteblin.Marketplace.entity.seller.dto.SellerCreationDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unused")
public class SellerServiceTest {
    @Mock
    SellerRepository sellerRepository;
    @Mock
    AccountRepository accountRepository;
    @Mock
    TokenCryptoService tokenCryptoService;
    @InjectMocks
    SellerService sellerService;

    String token;
    Account account;

    @BeforeEach
    void setup() {
        token = "token";
        account = mock(Account.class);
        lenient().when(tokenCryptoService.encrypt(anyString()))
                .thenAnswer(inv -> "v1:" + inv.getArgument(0));
    }

    @Test
    public void createSeller() {
        when(accountRepository.findById(account.getId())).thenReturn(Optional.of(account));
        when(sellerRepository.save(any(Seller.class))).thenAnswer(i -> i.getArgument(0));

        sellerService.createSeller(new SellerCreationDTO(account.getId(), token));
        ArgumentCaptor<Seller> captor = ArgumentCaptor.forClass(Seller.class);
        verify(sellerRepository).save(captor.capture());

        Seller seller = captor.getValue();
        assertThat(seller).isNotNull();
        assertThat(seller.getAccount().getId()).isEqualTo(account.getId());
        assertThat(seller.getMsToken()).isNotEqualTo(token);
        verify(tokenCryptoService).encrypt(token);
    }
}
