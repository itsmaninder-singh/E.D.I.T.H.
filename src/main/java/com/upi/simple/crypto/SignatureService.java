package com.upi.simple.crypto;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.util.Base64;

public final class SignatureService {

    private static final String SIGNATURE_ALGORITHM = "SHA256withECDSA";

    private SignatureService() {}

    public static String canonicalPayload(String senderVpa, String receiverVpa,
                                          String amount, String nonce, long signedAt) {
        return senderVpa + '|' + receiverVpa + '|' + amount + '|' + nonce + '|' + signedAt;
    }

    public static String sign(String canonicalPayload, PrivateKey privateKey) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initSign(privateKey);
            signature.update(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            throw new RuntimeException("Failed to sign payment payload", e);
        }
    }

    public static boolean verify(String canonicalPayload, String signatureBase64, PublicKey publicKey) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(canonicalPayload.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(signatureBase64));
        } catch (Exception e) {
            return false;
        }
    }
}
