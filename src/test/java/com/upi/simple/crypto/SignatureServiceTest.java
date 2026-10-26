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

    @Test
    void testDestinationCommitmentSealMatchesAndDetectsTamper() {
        String sender = "alice@demo";
        String receiver = "bob@demo";
        String amount = "250.00";
        String nonce = "nonce-abc-123";
        long signedAt = 1700000000000L;

        String seal = SignatureService.computeRecipientSeal(sender, receiver, amount, nonce, signedAt);
        assertNotNull(seal);
        assertEquals(64, seal.length());

        String sameSeal = SignatureService.computeRecipientSeal(sender, receiver, amount, nonce, signedAt);
        assertEquals(seal, sameSeal);

        String tamperedDestinationSeal = SignatureService.computeRecipientSeal(
                sender, "hacker@demo", amount, nonce, signedAt);
        assertNotEquals(seal, tamperedDestinationSeal);

        String tamperedAmountSeal = SignatureService.computeRecipientSeal(
                sender, receiver, "5000.00", nonce, signedAt);
        assertNotEquals(seal, tamperedAmountSeal);

        KeyPair keyPair = EcKeyGenerator.generate();
        String canonicalWithSeal = SignatureService.canonicalPayload(sender, receiver, amount, nonce, signedAt, seal);
        String signature = SignatureService.sign(canonicalWithSeal, keyPair.getPrivate());
        assertTrue(SignatureService.verify(canonicalWithSeal, signature, keyPair.getPublic()));

        String tamperedCanonical = SignatureService.canonicalPayload(
                sender, "hacker@demo", amount, nonce, signedAt, seal);
        assertFalse(SignatureService.verify(tamperedCanonical, signature, keyPair.getPublic()));
    }
}
