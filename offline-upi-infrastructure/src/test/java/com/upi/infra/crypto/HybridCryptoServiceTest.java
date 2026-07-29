package com.upi.infra.crypto;

import com.upi.application.offline.OfflinePaymentPayload;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HybridCryptoServiceTest {

    private HybridCryptoService crypto;

    @BeforeEach
    void setUp() throws Exception {
        ServerKeyHolder keyHolder = new ServerKeyHolder();
        keyHolder.init();
        crypto = new HybridCryptoService(keyHolder);
    }

    @Test
    void encryptDecryptRoundTrip() {
        OfflinePaymentPayload original = new OfflinePaymentPayload(
                "alice@demo", "bob@demo", new BigDecimal("123.45"),
                UUID.randomUUID().toString(), Instant.now().toEpochMilli());

        String ciphertext = crypto.encrypt(original);
        OfflinePaymentPayload decrypted = crypto.decrypt(ciphertext);

        assertEquals(original.senderVpa(), decrypted.senderVpa());
        assertEquals(original.receiverVpa(), decrypted.receiverVpa());
        assertEquals(0, original.amount().compareTo(decrypted.amount()));
        assertEquals(original.nonce(), decrypted.nonce());
    }

    @Test
    void tamperedCiphertextFailsDecryption() {
        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                "alice@demo", "bob@demo", new BigDecimal("50.00"),
                UUID.randomUUID().toString(), Instant.now().toEpochMilli());
        String ciphertext = crypto.encrypt(payload);

        char[] chars = ciphertext.toCharArray();
        chars[chars.length / 2] = chars[chars.length / 2] == 'A' ? 'B' : 'A';
        String tampered = new String(chars);

        assertThrows(RuntimeException.class, () -> crypto.decrypt(tampered));
    }

    @Test
    void sameCiphertextHashesIdentically() {
        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                "alice@demo", "bob@demo", new BigDecimal("10.00"),
                "fixed-nonce", 1000L);
        String ciphertext = crypto.encrypt(payload);

        assertEquals(crypto.hashCiphertext(ciphertext), crypto.hashCiphertext(ciphertext));
    }

    @Test
    void differentCiphertextsHashDifferently() {
        OfflinePaymentPayload payload1 = new OfflinePaymentPayload(
                "alice@demo", "bob@demo", new BigDecimal("10.00"), "nonce-1", 1000L);
        OfflinePaymentPayload payload2 = new OfflinePaymentPayload(
                "alice@demo", "bob@demo", new BigDecimal("10.00"), "nonce-2", 1000L);

        String hash1 = crypto.hashCiphertext(crypto.encrypt(payload1));
        String hash2 = crypto.hashCiphertext(crypto.encrypt(payload2));

        assertNotEquals(hash1, hash2);
    }
}
