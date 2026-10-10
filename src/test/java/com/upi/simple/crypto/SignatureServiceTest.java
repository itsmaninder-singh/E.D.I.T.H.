package com.upi.simple.crypto;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;

import static org.junit.jupiter.api.Assertions.*;

class SignatureServiceTest {

    @Test
    void testSignAndVerifySuccess() {
        KeyPair keyPair = EcKeyGenerator.generate();
        String canonical = SignatureService.canonicalPayload(
                "alice@demo", "bob@demo", "500.00", "nonce-12345", 1700000000000L);

        String signature = SignatureService.sign(canonical, keyPair.getPrivate());
        assertNotNull(signature);
        assertFalse(signature.isBlank());

        boolean valid = SignatureService.verify(canonical, signature, keyPair.getPublic());
        assertTrue(valid);
    }

    @Test
    void testTamperedPayloadFailsVerification() {
        KeyPair keyPair = EcKeyGenerator.generate();
        String canonical = SignatureService.canonicalPayload(
                "alice@demo", "bob@demo", "500.00", "nonce-12345", 1700000000000L);

        String signature = SignatureService.sign(canonical, keyPair.getPrivate());

        String tampered = SignatureService.canonicalPayload(
                "alice@demo", "bob@demo", "5000.00", "nonce-12345", 1700000000000L);

        boolean valid = SignatureService.verify(tampered, signature, keyPair.getPublic());
        assertFalse(valid);
    }

    @Test
    void testWrongKeyFailsVerification() {
        KeyPair aliceKeys = EcKeyGenerator.generate();
        KeyPair bobKeys = EcKeyGenerator.generate();

        String canonical = SignatureService.canonicalPayload(
                "alice@demo", "bob@demo", "100.00", "nonce-999", 1700000000000L);

        String signature = SignatureService.sign(canonical, aliceKeys.getPrivate());

        boolean valid = SignatureService.verify(canonical, signature, bobKeys.getPublic());
        assertFalse(valid);
    }
}
