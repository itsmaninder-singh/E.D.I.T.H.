package com.upi.infra.mesh;

import com.upi.application.offline.MeshPacket;
import com.upi.application.offline.OfflinePaymentPayload;
import com.upi.application.offline.ports.OfflineCryptoPort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
public class OfflinePacketDemoService {

    private final OfflineCryptoPort crypto;

    public OfflinePacketDemoService(OfflineCryptoPort crypto) {
        this.crypto = crypto;
    }

    public MeshPacket createPacket(String senderVpa, String receiverVpa, BigDecimal amount, int ttl) {
        OfflinePaymentPayload payload = new OfflinePaymentPayload(
                senderVpa, receiverVpa, amount,
                UUID.randomUUID().toString(),
                Instant.now().toEpochMilli());

        String ciphertext = crypto.encrypt(payload);

        return new MeshPacket(UUID.randomUUID().toString(), ttl, Instant.now().toEpochMilli(), ciphertext);
    }
}
