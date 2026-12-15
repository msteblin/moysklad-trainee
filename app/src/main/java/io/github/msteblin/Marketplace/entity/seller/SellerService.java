package io.github.msteblin.Marketplace.entity.seller;

import io.github.msteblin.Marketplace.config.CacheConfig;
import io.github.msteblin.Marketplace.crypto.TokenCryptoService;
import io.github.msteblin.Marketplace.entity.account.Account;
import io.github.msteblin.Marketplace.entity.account.AccountRepository;
import io.github.msteblin.Marketplace.entity.seller.dto.SellerCreationDTO;
import io.github.msteblin.Marketplace.entity.seller.dto.SellerDTO;
import io.github.msteblin.Marketplace.exception.NotFoundException;
import io.github.msteblin.MoySkladAPI.APIClient;
import io.github.msteblin.MoySkladAPI.types.Product;
import io.micrometer.core.annotation.Counted;
import io.micrometer.core.annotation.Timed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class SellerService {
    @Autowired
    private final SellerRepository sellerRepository;

    @Autowired
    private final AccountRepository accountRepository;

    @Autowired
    @SuppressWarnings("unused")
    private ObjectProvider<APIClient> apiProvider;

    @Autowired
    private TokenCryptoService tokenCryptoService;

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "create"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "create"})
    @Transactional
    public SellerDTO createSeller(SellerCreationDTO sellerCreationDTO) {
        Account account = accountRepository.findById(sellerCreationDTO.accountId())
                .orElseThrow(() -> new NotFoundException("account id=" + sellerCreationDTO.accountId()));
        String encryptedToken = tokenCryptoService.encrypt(sellerCreationDTO.msToken());
        Seller seller = new Seller(account, encryptedToken);
        Seller savedSeller = sellerRepository.save(seller);
        log.debug("Seller: {}, saved seller: {}", seller, savedSeller);
        log.info("Created seller, id={}", savedSeller.getId());
        return SellerDTO.fromSeller(savedSeller);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "get"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "get"})
    @Transactional(readOnly = true)
    public SellerDTO getSeller(UUID id) {
        Seller seller = sellerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("seller id=" + id));
        log.debug("Seller: {}", seller);
        log.info("Returning seller, id={}", seller.getId());
        return SellerDTO.fromSeller(seller);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "delete"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "delete"})
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.SELLER_GOODS_CACHE, key = "#sellerId")
    public void deleteSeller(UUID id) {
        log.info("Deleting seller, id={}", id);
        sellerRepository.deleteById(id);
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "getGoods"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "getGoods"})
    @Cacheable(cacheNames = CacheConfig.SELLER_GOODS_CACHE, key = "#sellerId")
    public List<Product> getGoods(UUID sellerId) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new NotFoundException("seller id=" + sellerId));
        String msToken = tokenCryptoService.decrypt(seller.getMsToken());
        List<Product> goods = apiProvider.getObject(msToken).products().getAll();
        log.debug("Seller: {}, goods: {}", seller, goods);
        log.info("Returning {} good(s) of seller, id={}", goods.size(), seller.getId());
        return goods;
    }

    @Timed(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "getGood"})
    @Counted(value = "moysklad-trainee.operation", extraTags = {"entity", "seller", "operation", "getGood"})
    public Product getGood(UUID sellerId, UUID goodId) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new NotFoundException("seller id=" + sellerId));
        String msToken = tokenCryptoService.decrypt(seller.getMsToken());
        Product good = apiProvider.getObject(msToken).products().get(goodId);
        log.debug("Seller: {}, good: {}", seller, good);
        log.info("Returning good of seller, good id={}, seller id={}", good.id(), seller.getId());
        return good;
    }

    @CacheEvict(cacheNames = CacheConfig.SELLER_GOODS_CACHE, key = "#sellerId")
    public void evictSellerGoodsCache(UUID sellerId) {
    }

    @CacheEvict(cacheNames = CacheConfig.SELLER_GOODS_CACHE, allEntries = true)
    public void evictAllSellerGoodsCache() {
    }
}
