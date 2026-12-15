package io.github.msteblin.Marketplace.crypto;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.crypto")
public record CryptoProperties(
        String msTokenEncryptionKey
) {
}
