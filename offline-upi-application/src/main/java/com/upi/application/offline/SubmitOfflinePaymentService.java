package com.upi.application.offline;

import com.upi.application.offline.ports.OfflineCryptoPort;
import com.upi.application.payment.SettlementService;
import com.upi.application.payment.ports.IdempotencyKeyPort;
import com.upi.domain.common.Money;
import com.upi.domain.exception.DomainException;
import com.upi.domain.ports.out.TransactionRepositoryPort;
import com.upi.domain.ports.out.UpiIdRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.transaction.Transaction;
import com.upi.domain.upi.UpiId;
import com.upi.domain.wallet.Wallet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class SubmitOfflinePaymentService {

    private static final Logger log = LoggerFactory.getLogger(SubmitOfflinePaymentService.class);

    private final OfflineCryptoPort crypto;
    private final IdempotencyKeyPort idempotency;
    private final UpiIdRepositoryPort upiIdRepository;
    private final WalletRepositoryPort walletRepository;
    private final TransactionRepositoryPort transactionRepository;
    private final SettlementService settlementService;

    @Value("${upi.offline.packet-max-age-seconds:86400}")
    private long maxAgeSeconds;

    public SubmitOfflinePaymentService(OfflineCryptoPort crypto,
                                       IdempotencyKeyPort idempotency,
                                       UpiIdRepositoryPort upiIdRepository,
                                       WalletRepositoryPort walletRepository,
                                       TransactionRepositoryPort transactionRepository,
                                       SettlementService settlementService) {
        this.crypto = crypto;
        this.idempotency = idempotency;
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.settlementService = settlementService;
    }

    public OfflineIngestResult ingest(MeshPacket packet) {
        String packetHash;
        try {
            packetHash = crypto.hashCiphertext(packet.getCiphertext());
        } catch (Exception e) {
            return OfflineIngestResult.invalid("?", "malformed_ciphertext");
        }

        var alreadySettled = transactionRepository.findByIdempotencyKey(packetHash);
        if (alreadySettled.isPresent()) {
            log.info("DUPLICATE packet {} — already settled as txn {}",
                    shortHash(packetHash), alreadySettled.get().getId());
            return OfflineIngestResult.duplicate(packetHash);
        }
        if (!idempotency.claim(packetHash)) {
            return OfflineIngestResult.duplicate(packetHash);
        }

        OfflinePaymentPayload payload;
        try {
            payload = crypto.decrypt(packet.getCiphertext());
        } catch (Exception e) {
            log.warn("Decryption failed for packet {}: {}", shortHash(packetHash), e.getMessage());
            return OfflineIngestResult.invalid(packetHash, "decryption_failed");
        }

        long ageSeconds = (Instant.now().toEpochMilli() - payload.signedAt()) / 1000;
        if (ageSeconds > maxAgeSeconds) {
            return OfflineIngestResult.invalid(packetHash, "stale_packet");
        }
        if (ageSeconds < -300) {
            return OfflineIngestResult.invalid(packetHash, "future_dated");
        }

        UpiId senderUpi = upiIdRepository.findByVpa(payload.senderVpa()).orElse(null);
        UpiId receiverUpi = upiIdRepository.findByVpa(payload.receiverVpa()).orElse(null);
        if (senderUpi == null || receiverUpi == null) {
            return OfflineIngestResult.invalid(packetHash, "unknown_vpa");
        }
        Wallet senderWallet = walletRepository.findByUserId(senderUpi.getUserId()).orElse(null);
        Wallet receiverWallet = walletRepository.findByUserId(receiverUpi.getUserId()).orElse(null);
        if (senderWallet == null || receiverWallet == null) {
            return OfflineIngestResult.invalid(packetHash, "wallet_not_found");
        }

        Transaction transaction = Transaction.initiate(
                packetHash, senderWallet.getId(), receiverWallet.getId(), Money.of(payload.amount()));
        transactionRepository.save(transaction);

        try {
            Transaction settled = settlementService.settle(transaction);
            log.info("SETTLED offline packet {} as txn {}", shortHash(packetHash), settled.getId());
            return OfflineIngestResult.settled(packetHash, settled.getId());
        } catch (DomainException ex) {
            log.warn("Offline packet {} rejected: {}", shortHash(packetHash), ex.getMessage());
            return OfflineIngestResult.rejected(packetHash, ex.getMessage());
        }
    }

    private String shortHash(String hash) {
        return hash.length() > 12 ? hash.substring(0, 12) + "..." : hash;
    }
}
