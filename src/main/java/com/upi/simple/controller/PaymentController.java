package com.upi.simple.controller;

import com.upi.simple.dto.SubmitPaymentRequest;
import com.upi.simple.dto.TransactionHistoryItemResponse;
import com.upi.simple.dto.TransactionResponse;
import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.UpiId;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.TransactionNotFoundException;
import com.upi.simple.exception.WalletNotFoundException;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UpiIdRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.service.PaymentService;
import com.upi.simple.service.TransactionExportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final UpiIdRepository upiIdRepository;
    private final TransactionExportService transactionExportService;

    public PaymentController(PaymentService paymentService, TransactionRepository transactionRepository,
                             WalletRepository walletRepository, UpiIdRepository upiIdRepository,
                             TransactionExportService transactionExportService) {
        this.paymentService = paymentService;
        this.transactionRepository = transactionRepository;
        this.walletRepository = walletRepository;
        this.upiIdRepository = upiIdRepository;
        this.transactionExportService = transactionExportService;
    }

    @GetMapping
    public ResponseEntity<List<TransactionHistoryItemResponse>> list(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        Wallet myWallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId.toString()));

        List<Transaction> txns = transactionRepository.findAllForWallet(myWallet.getId());
        Map<UUID, String> vpaByWalletId = new HashMap<>();

        List<TransactionHistoryItemResponse> items = txns.stream().map(t -> {
            boolean sent = myWallet.getId().equals(t.getSenderWalletId());
            UUID counterpartyWalletId = sent ? t.getReceiverWalletId() : t.getSenderWalletId();
            String counterpartyVpa = vpaByWalletId.computeIfAbsent(counterpartyWalletId, wId ->
                    walletRepository.findById(wId)
                            .flatMap(w -> upiIdRepository.findFirstByUserIdAndActiveTrue(w.getUserId()))
                            .map(UpiId::getVpa)
                            .orElse(wId.toString().substring(0, 8)));

            return new TransactionHistoryItemResponse(
                    t.getId().toString(),
                    sent ? "SENT" : "RECEIVED",
                    counterpartyVpa,
                    t.getAmount(),
                    t.getStatus().name(),
                    t.getFailureReason(),
                    t.getCreatedAt(),
                    t.getSettledAt());
        }).toList();

        return ResponseEntity.ok(items);
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> submit(@Valid @RequestBody SubmitPaymentRequest request,
                                                       Authentication authentication) {
        UUID senderUserId = (UUID) authentication.getPrincipal();
        Transaction transaction = paymentService.submit(
                senderUserId, request.receiverVpa(), request.amount(), request.idempotencyKey());
        return ResponseEntity.ok(toResponse(transaction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getById(@PathVariable UUID id, Authentication authentication) {
        UUID callerId = (UUID) authentication.getPrincipal();
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id.toString()));

        boolean isSender = walletRepository.findById(transaction.getSenderWalletId())
                .map(Wallet::getUserId).map(callerId::equals).orElse(false);
        boolean isReceiver = walletRepository.findById(transaction.getReceiverWalletId())
                .map(Wallet::getUserId).map(callerId::equals).orElse(false);
        if (!isSender && !isReceiver) {
            throw new AccessDeniedException("Not authorized to view this transaction");
        }

        return ResponseEntity.ok(toResponse(transaction));
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        String csv = transactionExportService.exportCsv(userId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"transactions.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    private TransactionResponse toResponse(Transaction t) {
        return new TransactionResponse(
                t.getId().toString(), t.getStatus().name(), t.getAmount(), t.getFailureReason(),
                t.getCreatedAt(), t.getSettledAt());
    }
}
