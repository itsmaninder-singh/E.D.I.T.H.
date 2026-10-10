package com.upi.simple.crypto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class HybridCryptoServiceTest {

    private HybridCryptoService cryptoService;

    @BeforeEach
    void setUp() throws Exception {
        ServerKeyHolder serverKeyHolder = new ServerKeyHolder();
        serverKeyHolder.init();
        cryptoService = new HybridCryptoService(serverKeyHolder);
    }

    @Test
    void testEncryptAndDecryptRoundTrip() {
        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                "alice@demo",
                "bob@demo",
                new BigDecimal("250.50"),
                "unique-nonce-123",
                System.currentTimeMillis(),
                "mock-base64-signature"
        );

        String encrypted = cryptoService.encrypt(payload);
        assertNotNull(encrypted);
        assertFalse(encrypted.isBlank());

        OfflinePaymentPayload decrypted = cryptoService.decrypt(encrypted);
        assertNotNull(decrypted);
        assertEquals(payload.getSenderVpa(), decrypted.getSenderVpa());
        assertEquals(payload.getReceiverVpa(), decrypted.getReceiverVpa());
        assertEquals(payload.getAmount(), decrypted.getAmount());
        assertEquals(payload.getNonce(), decrypted.getNonce());
        assertEquals(payload.getSignedAt(), decrypted.getSignedAt());
        assertEquals(payload.getSignature(), decrypted.getSignature());
    }

    @Test
    void testHashCiphertextIsDeterministic() {
        String testCiphertext = "YWJjZGVmZ2hpamtsbW5vcHFyc3R1dnd4eXo=";
        String hash1 = cryptoService.hashCiphertext(testCiphertext);
        String hash2 = cryptoService.hashCiphertext(testCiphertext);

        assertNotNull(hash1);
        assertEquals(hash1, hash2);
        assertEquals(64, hash1.length()); // SHA-256 hex string is 64 chars
    }

    @Test
    void testDecryptInvalidCiphertextThrows() {
        assertThrows(RuntimeException.class, () -> cryptoService.decrypt("not-a-valid-ciphertext"));
    }
}
