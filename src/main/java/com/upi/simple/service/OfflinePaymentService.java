package com.upi.simple.service;

import com.upi.simple.crypto.EcKeyGenerator;
import com.upi.simple.crypto.HybridCryptoService;
import com.upi.simple.crypto.OfflinePaymentPayload;
import com.upi.simple.crypto.SignatureService;
import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.UpiId;
import com.upi.simple.entity.UserSigningKey;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.AppException;
import com.upi.simple.mesh.MeshPacket;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UpiIdRepository;
import com.upi.simple.repository.UserSigningKeyRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.state.TransactionState;
import com.upi.simple.state.TransactionStateMachine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.security.PublicKey;
import java.time.Instant;
import java.util.UUID;

@Service
public class OfflinePaymentService {

    private static final Logger log = LoggerFactory.getLogger(OfflinePaymentService.class);

    private final HybridCryptoService crypto;
    private final UpiIdRepository upiIdRepository;
    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final UserSigningKeyRepository userSigningKeyRepository;
    private final PaymentService paymentService;
    private final TransactionStateMachine stateMachine;

    @Value("${upi.offline.packet-max-age-seconds:86400}")
    private long maxAgeSeconds;

    public OfflinePaymentService(HybridCryptoService crypto, UpiIdRepository upiIdRepository,
                                 WalletRepository walletRepository, TransactionRepository transactionRepository,
                                 UserSigningKeyRepository userSigningKeyRepository, PaymentService paymentService,
                                 TransactionStateMachine stateMachine) {
        this.crypto = crypto;
        this.upiIdRepository = upiIdRepository;
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.userSigningKeyRepository = userSigningKeyRepository;
        this.paymentService = paymentService;
        this.stateMachine = stateMachine;
    }

    public OfflineIngestResult ingest(MeshPacket packet) {
        String packetHash;
        try {
            packetHash = crypto.hashCiphertext(packet.getCiphertext());
        } catch (Exception e) {
            return OfflineIngestResult.invalid("?", "malformed_ciphertext");
        }

        if (transactionRepository.findByIdempotencyKey(packetHash).isPresent()) {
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

        UserSigningKey signingKey = userSigningKeyRepository.findByUserId(senderUpi.getUserId()).orElse(null);
        if (signingKey == null) {
            return OfflineIngestResult.invalid(packetHash, "no_signing_key");
        }
        if (payload.getSignature() == null) {
            return OfflineIngestResult.invalid(packetHash, "missing_signature");
        }

        if (payload.getRecipientSeal() != null) {
            String expectedSeal = SignatureService.computeRecipientSeal(
                    payload.getSenderVpa(), payload.getReceiverVpa(),
                    payload.getAmount().toPlainString(), payload.getNonce(), payload.getSignedAt());
            if (!expectedSeal.equalsIgnoreCase(payload.getRecipientSeal())) {
                log.warn("Destination commitment seal mismatch for packet {}: expected {} but got {}",
                        shortHash(packetHash), expectedSeal, payload.getRecipientSeal());
                return OfflineIngestResult.invalid(packetHash, "destination_seal_mismatch");
            }
        }

        if (packet.getRecipientSeal() != null && payload.getRecipientSeal() != null) {
            if (!packet.getRecipientSeal().equalsIgnoreCase(payload.getRecipientSeal())) {
                log.warn("Outer packet seal mismatch for packet {}", shortHash(packetHash));
                return OfflineIngestResult.invalid(packetHash, "outer_seal_mismatch");
            }
        }

        PublicKey senderPublicKey = EcKeyGenerator.decodePublicKey(signingKey.getPublicKey());
        boolean signatureValid = false;
        if (payload.getRecipientSeal() != null) {
            String canonicalWithSeal = SignatureService.canonicalPayload(
                    payload.getSenderVpa(), payload.getReceiverVpa(),
                    payload.getAmount().toPlainString(), payload.getNonce(), payload.getSignedAt(),
                    payload.getRecipientSeal());
            signatureValid = SignatureService.verify(canonicalWithSeal, payload.getSignature(), senderPublicKey);
        }
        if (!signatureValid) {
            String canonical = SignatureService.canonicalPayload(
                    payload.getSenderVpa(), payload.getReceiverVpa(),
                    payload.getAmount().toPlainString(), payload.getNonce(), payload.getSignedAt());
            signatureValid = SignatureService.verify(canonical, payload.getSignature(), senderPublicKey);
        }
        if (!signatureValid) {
            log.warn("Signature verification FAILED for packet {} claiming to be from {}",
                    shortHash(packetHash), payload.getSenderVpa());
            return OfflineIngestResult.invalid(packetHash, "signature_invalid");
        }

        Wallet senderWallet = walletRepository.findByUserId(senderUpi.getUserId()).orElse(null);
        Wallet receiverWallet = walletRepository.findByUserId(receiverUpi.getUserId()).orElse(null);
        if (senderWallet == null || receiverWallet == null) {
            return OfflineIngestResult.invalid(packetHash, "wallet_not_found");
        }
        if (senderWallet.getId().equals(receiverWallet.getId())) {
            return OfflineIngestResult.invalid(packetHash, "self_payment");
        }

        try {
            senderWallet.consumeOfflineQuota(payload.getAmount());
            walletRepository.saveAndFlush(senderWallet);
        } catch (AppException ex) {
            log.warn("Offline quota rejected for packet {}: {}", shortHash(packetHash), ex.getMessage());
            return OfflineIngestResult.rejected(packetHash, "offline_quota_exceeded");
        } catch (ObjectOptimisticLockingFailureException ex) {
            if (transactionRepository.findByIdempotencyKey(packetHash).isPresent()) {
                return OfflineIngestResult.duplicate(packetHash);
            }
            log.warn("Concurrent wallet update while consuming offline quota for packet {}", shortHash(packetHash));
            return OfflineIngestResult.rejected(packetHash, "concurrent_update_conflict");
        }

        Transaction transaction = new Transaction();
        transaction.setIdempotencyKey(packetHash);
        transaction.setSenderWalletId(senderWallet.getId());
        transaction.setReceiverWalletId(receiverWallet.getId());
        transaction.setAmount(payload.getAmount());
        transaction.setStatus(TransactionState.CREATED);

        stateMachine.transition(transaction, TransactionState.SIGNED);
        stateMachine.transition(transaction, TransactionState.ENCRYPTED);
        stateMachine.transition(transaction, TransactionState.RELAYED);
        stateMachine.transition(transaction, TransactionState.RECEIVED);
        stateMachine.transition(transaction, TransactionState.VERIFIED);

        try {
            transactionRepository.saveAndFlush(transaction);
        } catch (DataIntegrityViolationException e) {
            log.info("DUPLICATE packet {} — lost the race to a concurrent bridge upload", shortHash(packetHash));
            safeRollbackQuota(senderWallet.getId(), payload.getAmount());
            return OfflineIngestResult.duplicate(packetHash);
        }

        try {
            Transaction settled = paymentService.settle(transaction);
            log.info("SETTLED offline packet {} as txn {}", shortHash(packetHash), settled.getId());
            return OfflineIngestResult.settled(packetHash, settled.getId().toString());
        } catch (AppException ex) {
            log.warn("Offline packet {} rejected: {}", shortHash(packetHash), ex.getMessage());
            safeRollbackQuota(senderWallet.getId(), payload.getAmount());
            return OfflineIngestResult.rejected(packetHash, ex.getMessage());
        } catch (RuntimeException ex) {
            log.warn("Offline packet {} failed during settlement: {}", shortHash(packetHash), ex.getMessage());
            safeRollbackQuota(senderWallet.getId(), payload.getAmount());
            throw ex;
        }
    }

    private void safeRollbackQuota(UUID walletId, BigDecimal amount) {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                Wallet fresh = walletRepository.findById(walletId).orElse(null);
                if (fresh == null) {
                    return;
                }
                fresh.rollbackOfflineQuota(amount);
                walletRepository.saveAndFlush(fresh);
                return;
            } catch (ObjectOptimisticLockingFailureException ignored) {
            }
        }
        log.warn("Could not rollback offline quota for wallet {} after retries", walletId);
    }

    private String shortHash(String hash) {
        return hash.length() > 12 ? hash.substring(0, 12) + "..." : hash;
    }
}
