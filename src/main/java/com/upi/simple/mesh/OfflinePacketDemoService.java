package com.upi.simple.mesh;

import com.upi.simple.crypto.HybridCryptoService;
import com.upi.simple.crypto.OfflinePaymentPayload;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class OfflinePacketDemoService {

    private final HybridCryptoService crypto;

    public OfflinePacketDemoService(HybridCryptoService crypto) {
        this.crypto = crypto;
    }

    public MeshPacket createPacket(String senderVpa, String receiverVpa, BigDecimal amount, int ttl) {
        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                senderVpa, receiverVpa, amount, UUID.randomUUID().toString(), Instant.now().toEpochMilli());
        String ciphertext = crypto.encrypt(payload);
        return new MeshPacket(UUID.randomUUID().toString(), ttl, Instant.now().toEpochMilli(), ciphertext);
    }
}
