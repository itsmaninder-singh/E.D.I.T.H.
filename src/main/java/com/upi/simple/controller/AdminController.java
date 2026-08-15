package com.upi.simple.controller;

import com.upi.simple.dto.*;
import com.upi.simple.entity.AuditLog;
import com.upi.simple.entity.FraudAlert;
import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.User;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.UserNotFoundException;
import com.upi.simple.repository.AuditLogRepository;
import com.upi.simple.repository.FraudAlertRepository;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UserRepository;
import com.upi.simple.service.AuditService;
import com.upi.simple.service.PaymentService;
import com.upi.simple.service.WalletService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final WalletService walletService;
    private final UserRepository userRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final TransactionRepository transactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final PaymentService paymentService;

    public AdminController(WalletService walletService, UserRepository userRepository,
                           FraudAlertRepository fraudAlertRepository, TransactionRepository transactionRepository,
                           AuditLogRepository auditLogRepository, AuditService auditService,
                           PaymentService paymentService) {
        this.walletService = walletService;
        this.userRepository = userRepository;
        this.fraudAlertRepository = fraudAlertRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.paymentService = paymentService;
    }

    @PostMapping("/users/{email}/freeze-wallet")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WalletResponse> freezeWallet(@PathVariable String email, Authentication authentication) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        Wallet wallet = walletService.freeze(user.getId());
        auditService.record((UUID) authentication.getPrincipal(), "ADMIN_FREEZE_WALLET", "WALLET",
                wallet.getId().toString(), "target=" + email);
        return ResponseEntity.ok(toResponse(wallet));
    }

    @PostMapping("/users/{email}/unfreeze-wallet")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<WalletResponse> unfreezeWallet(@PathVariable String email, Authentication authentication) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        Wallet wallet = walletService.unfreeze(user.getId());
        auditService.record((UUID) authentication.getPrincipal(), "ADMIN_UNFREEZE_WALLET", "WALLET",
                wallet.getId().toString(), "target=" + email);
        return ResponseEntity.ok(toResponse(wallet));
    }

    @PostMapping("/users/{email}/blacklist")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> blacklistUser(@PathVariable String email, Authentication authentication) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new UserNotFoundException(email));
        user.setStatus("BLACKLISTED");
        userRepository.save(user);
        walletService.freeze(user.getId());
        auditService.record((UUID) authentication.getPrincipal(), "ADMIN_BLACKLIST_USER", "USER",
                user.getId().toString(), "target=" + email);
        return ResponseEntity.ok(Map.of("email", email, "status", "BLACKLISTED"));
    }

    @PostMapping("/transactions/{id}/reverse")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TransactionResponse> reverseTransaction(@PathVariable UUID id, Authentication authentication) {
        Transaction reversed = paymentService.reverse(id, (UUID) authentication.getPrincipal());
        return ResponseEntity.ok(toTransactionResponse(reversed));
    }

    @GetMapping("/transactions/search")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<TransactionResponse>> searchTransactions(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Transaction> results = (status == null || status.isBlank())
                ? transactionRepository.findAllByOrderByCreatedAtDesc(pageable)
                : transactionRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return ResponseEntity.ok(results.map(this::toTransactionResponse).getContent());
    }

    @GetMapping("/fraud-alerts")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<FraudAlertResponse>> fraudAlerts() {
        List<FraudAlertResponse> alerts = fraudAlertRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toAlertResponse).toList();
        return ResponseEntity.ok(alerts);
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AuditLogResponse>> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        Pageable pageable = PageRequest.of(page, size);
        List<AuditLogResponse> logs = auditLogRepository.findAllByOrderByOccurredAtDesc(pageable)
                .stream().map(this::toAuditResponse).toList();
        return ResponseEntity.ok(logs);
    }

    private WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(wallet.getId().toString(), wallet.getBalance(),
                wallet.getDailyLimit(), wallet.getSpentToday(), wallet.getStatus());
    }

    private FraudAlertResponse toAlertResponse(FraudAlert alert) {
        return new FraudAlertResponse(alert.getId().toString(), alert.getWalletId().toString(),
                alert.getRuleTriggered(), alert.getRiskScore(), alert.isResolved(), alert.getCreatedAt());
    }

    private TransactionResponse toTransactionResponse(Transaction t) {
        return new TransactionResponse(t.getId().toString(), t.getStatus(), t.getAmount(),
                t.getFailureReason(), t.getCreatedAt(), t.getSettledAt());
    }

    private AuditLogResponse toAuditResponse(AuditLog log) {
        return new AuditLogResponse(log.getId().toString(),
                log.getActorId() == null ? null : log.getActorId().toString(),
                log.getAction(), log.getEntityType(), log.getEntityId(), log.getMetadata(), log.getOccurredAt());
    }
}
