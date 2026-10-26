package com.upi.simple.mesh;

import com.upi.simple.crypto.DeviceKeyStore;
import com.upi.simple.crypto.HybridCryptoService;
import com.upi.simple.crypto.OfflinePaymentPayload;
import com.upi.simple.crypto.SignatureService;
import com.upi.simple.entity.UpiId;
import com.upi.simple.exception.NoSigningKeyException;
import com.upi.simple.repository.UpiIdRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.PrivateKey;
import java.time.Instant;
import java.util.UUID;

@Service
public class OfflinePacketDemoService {

    private final HybridCryptoService crypto;
    private final UpiIdRepository upiIdRepository;
    private final DeviceKeyStore deviceKeyStore;

    public OfflinePacketDemoService(HybridCryptoService crypto, UpiIdRepository upiIdRepository,
                                    DeviceKeyStore deviceKeyStore) {
        this.crypto = crypto;
        this.upiIdRepository = upiIdRepository;
        this.deviceKeyStore = deviceKeyStore;
    }

    public MeshPacket createPacket(String senderVpa, String receiverVpa, BigDecimal amount, int ttl) {
        UpiId senderUpi = upiIdRepository.findByVpa(senderVpa)
                .orElseThrow(() -> new NoSigningKeyException(senderVpa));

        if (!deviceKeyStore.has(senderUpi.getUserId())) {
            throw new NoSigningKeyException(senderVpa);
        }
        PrivateKey senderPrivateKey = deviceKeyStore.get(senderUpi.getUserId());

        String nonce = UUID.randomUUID().toString();
        long signedAt = Instant.now().toEpochMilli();
        String amountStr = amount.toPlainString();

        String recipientSeal = SignatureService.computeRecipientSeal(senderVpa, receiverVpa, amountStr, nonce, signedAt);
        String canonical = SignatureService.canonicalPayload(senderVpa, receiverVpa, amountStr, nonce, signedAt, recipientSeal);
        String signature = SignatureService.sign(canonical, senderPrivateKey);

        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                senderVpa, receiverVpa, amount, nonce, signedAt, signature, recipientSeal);

        String ciphertext = crypto.encrypt(payload);
        return new MeshPacket(UUID.randomUUID().toString(), ttl, Instant.now().toEpochMilli(), ciphertext, recipientSeal);
    }
}
