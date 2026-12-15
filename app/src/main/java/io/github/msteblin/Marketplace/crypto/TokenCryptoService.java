package io.github.msteblin.Marketplace.crypto;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.encrypt.AesGcmBytesEncryptor;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
@EnableConfigurationProperties(CryptoProperties.class)
public class TokenCryptoService {
    public static final String CURRENT_VERSION_PREFIX = "v1:";
    private static final int KEY_LENGTH_BYTES = 32;

    private final BytesEncryptor encryptor;

    public TokenCryptoService(CryptoProperties properties) {
        String encodedKey = properties.msTokenEncryptionKey();
        if (encodedKey == null || encodedKey.isBlank()) {
            throw new IllegalStateException(
                    "MS_TOKEN_ENCRYPTION_KEY must be set to a Base64-encoded 256-bit key"
            );
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(encodedKey.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("MS_TOKEN_ENCRYPTION_KEY is not valid base64", e);
        }
        if (keyBytes.length != KEY_LENGTH_BYTES) {
            throw new IllegalStateException(
                    "MS_TOKEN_ENCRYPTION_KEY must decode to %d bytes, got %d"
                            .formatted(KEY_LENGTH_BYTES, keyBytes.length)
            );
        }
        SecretKey secretKey = new SecretKeySpec(keyBytes, "AES");
        this.encryptor = AesGcmBytesEncryptor.withSecretKey(secretKey).build();
    }

    public String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            throw new IllegalArgumentException("Token must not be blank");
        }
        byte[] encrypted = encryptor.encrypt(plaintext.getBytes(StandardCharsets.UTF_8));
        return CURRENT_VERSION_PREFIX + Base64.getEncoder().encodeToString(encrypted);
    }

    public String decrypt(String encryptedToken) {
        if (encryptedToken == null || !encryptedToken.startsWith(CURRENT_VERSION_PREFIX)) {
            throw new IllegalArgumentException("Unsupported or unencrypted token format");
        }
        try {
            byte[] payload = Base64.getDecoder()
                    .decode(encryptedToken.substring(CURRENT_VERSION_PREFIX.length()));
            byte[] decrypted = encryptor.decrypt(payload);
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (RuntimeException e) {
            throw new IllegalStateException("Failed to decrypt token", e);
        }
    }

    public boolean isEncrypted(String value) {
        return value != null && value.startsWith(CURRENT_VERSION_PREFIX);
    }
}
