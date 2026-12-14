package io.github.msteblin.Marketplace;

import io.github.msteblin.Marketplace.entity.seller.SellerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/internal")
public class InternalController {
    @Autowired
    SellerService sellerService;

    @GetMapping("/instance")
    public String getInstance() {
        return System.getenv().getOrDefault("HOSTNAME", "unknown");
    }

    @DeleteMapping("/evict-cache")
    public void evictSellerGoodsCache(@RequestParam UUID sellerId) {
        sellerService.evictSellerGoodsCache(sellerId);
    }
}
