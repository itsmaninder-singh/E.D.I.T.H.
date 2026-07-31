package com.upi.simple.service;

import com.upi.simple.crypto.HybridCryptoService;
import com.upi.simple.crypto.OfflinePaymentPayload;
import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.UpiId;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.AppException;
import com.upi.simple.mesh.MeshPacket;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UpiIdRepository;
import com.upi.simple.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OfflinePaymentService {

    private static final Logger log = LoggerFactory.getLogger(OfflinePaymentService.class);
    private final ConcurrentHashMap<String, Boolean> claimedHashes = new ConcurrentHashMap<>();

    private final HybridCryptoService crypto;
    private final UpiIdRepository upiIdRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final PaymentService paymentService;

    @Value("${upi.offline.packet-max-age-seconds:86400}")
    private long maxAgeSeconds;

    public OfflinePaymentService(HybridCryptoService crypto, UpiIdRepository upiIdRepository,
                                 WalletRepository walletRepository, TransactionRepository transactionRepository,
                                 PaymentService paymentService) {
        this.crypto = crypto;
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.paymentService = paymentService;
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
            return OfflineIngestResult.duplicate(packetHash);
        }
        if (claimedHashes.putIfAbsent(packetHash, Boolean.TRUE) != null) {
            return OfflineIngestResult.duplicate(packetHash);
        }

        OfflinePaymentPayload payload;
        try {
            payload = crypto.decrypt(packet.getCiphertext());
        } catch (Exception e) {
            log.warn("Decryption failed for packet {}: {}", shortHash(packetHash), e.getMessage());
            return OfflineIngestResult.invalid(packetHash, "decryption_failed");
        }

        long ageSeconds = (Instant.now().toEpochMilli() - payload.getSignedAt()) / 1000;
        if (ageSeconds > maxAgeSeconds) {
            return OfflineIngestResult.invalid(packetHash, "stale_packet");
        }
        if (ageSeconds < -300) {
            return OfflineIngestResult.invalid(packetHash, "future_dated");
        }

        UpiId senderUpi = upiIdRepository.findByVpa(payload.getSenderVpa()).orElse(null);
        UpiId receiverUpi = upiIdRepository.findByVpa(payload.getReceiverVpa()).orElse(null);
        if (senderUpi == null || receiverUpi == null) {
            return OfflineIngestResult.invalid(packetHash, "unknown_vpa");
        }
        Wallet senderWallet = walletRepository.findByUserId(senderUpi.getUserId()).orElse(null);
        Wallet receiverWallet = walletRepository.findByUserId(receiverUpi.getUserId()).orElse(null);
        if (senderWallet == null || receiverWallet == null) {
            return OfflineIngestResult.invalid(packetHash, "wallet_not_found");
        }

        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(packetHash);
        transaction.setSenderWalletId(senderWallet.getId());
        transaction.setReceiverWalletId(receiverWallet.getId());
        transaction.setAmount(payload.getAmount());
        transaction.setStatus("PENDING");
        transactionRepository.save(transaction);

        try {
            Transaction settled = paymentService.settle(transaction);
            log.info("SETTLED offline packet {} as txn {}", shortHash(packetHash), settled.getId());
            return OfflineIngestResult.settled(packetHash, settled.getId().toString());
        } catch (AppException ex) {
            log.warn("Offline packet {} rejected: {}", shortHash(packetHash), ex.getMessage());
            return OfflineIngestResult.rejected(packetHash, ex.getMessage());
        }
    }

    private String shortHash(String hash) {
        return hash.length() > 12 ? hash.substring(0, 12) + "..." : hash;
    }
}
