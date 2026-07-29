package com.upi.api.controller;

import com.upi.api.dto.SubmitPaymentRequest;
import com.upi.api.dto.TransactionResponse;
import com.upi.application.payment.SubmitPaymentService;
import com.upi.domain.common.Money;
import com.upi.domain.exception.TransactionNotFoundException;
import com.upi.domain.ports.out.TransactionRepositoryPort;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.transaction.Transaction;
import com.upi.domain.wallet.Wallet;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@Tag(name = "Payments", description = "Transaction Engine — submit and look up payments")
public class PaymentController {

    private final SubmitPaymentService submitPaymentService;
    private final TransactionRepositoryPort transactionRepository;
    private final WalletRepositoryPort walletRepository;

    public PaymentController(SubmitPaymentService submitPaymentService,
                             TransactionRepositoryPort transactionRepository,
                             WalletRepositoryPort walletRepository) {
        this.submitPaymentService = submitPaymentService;
        this.transactionRepository = transactionRepository;
        this.walletRepository = walletRepository;
    }

    @PostMapping
    public ResponseEntity<TransactionResponse> submit(@Valid @RequestBody SubmitPaymentRequest request,
                                                      Authentication authentication) {
        UUID senderUserId = (UUID) authentication.getPrincipal();
        Transaction transaction = submitPaymentService.submit(
                senderUserId, request.receiverVpa(), Money.of(request.amount()), request.idempotencyKey());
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

    private TransactionResponse toResponse(Transaction t) {
        return new TransactionResponse(
                t.getId().toString(), t.getStatus().name(), t.getAmount().asBigDecimal(),
                t.getFailureReason(), t.getCreatedAt(), t.getSettledAt());
    }
}
