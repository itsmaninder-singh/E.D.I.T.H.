package com.upi.simple.crypto;

import java.math.BigDecimal;

public class OfflinePaymentPayload {

    private String senderVpa;
    private String receiverVpa;
    private BigDecimal amount;
    private String nonce;
    private Long signedAt;
    private String signature;
    private String recipientSeal;

    public OfflinePaymentPayload() {}

    public OfflinePaymentPayload(String senderVpa, String receiverVpa, BigDecimal amount,
                                 String nonce, Long signedAt, String signature) {
        this(senderVpa, receiverVpa, amount, nonce, signedAt, signature, null);
    }

    public OfflinePaymentPayload(String senderVpa, String receiverVpa, BigDecimal amount,
                                 String nonce, Long signedAt, String signature, String recipientSeal) {
        this.senderVpa = senderVpa;
        this.receiverVpa = receiverVpa;
        this.amount = amount;
        this.nonce = nonce;
        this.signedAt = signedAt;
        this.signature = signature;
        this.recipientSeal = recipientSeal;
    }

    public String getSenderVpa() { return senderVpa; }
    public void setSenderVpa(String senderVpa) { this.senderVpa = senderVpa; }
    public String getReceiverVpa() { return receiverVpa; }
    public void setReceiverVpa(String receiverVpa) { this.receiverVpa = receiverVpa; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getNonce() { return nonce; }
    public void setNonce(String nonce) { this.nonce = nonce; }
    public Long getSignedAt() { return signedAt; }
    public void setSignedAt(Long signedAt) { this.signedAt = signedAt; }
    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
    public String getRecipientSeal() { return recipientSeal; }
    public void setRecipientSeal(String recipientSeal) { this.recipientSeal = recipientSeal; }
}
