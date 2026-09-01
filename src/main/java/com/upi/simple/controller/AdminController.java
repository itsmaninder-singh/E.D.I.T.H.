package com.upi.simple.controller;

import com.upi.simple.dto.*;
import com.upi.simple.entity.AuditLog;
import com.upi.simple.entity.FraudAlert;
import com.upi.simple.entity.ReconciliationIssue;
import com.upi.simple.entity.Transaction;
import com.upi.simple.entity.User;
import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.UserNotFoundException;
import com.upi.simple.repository.AuditLogRepository;
import com.upi.simple.repository.FraudAlertRepository;
import com.upi.simple.repository.ReconciliationIssueRepository;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.UserRepository;
import com.upi.simple.service.AuditService;
import com.upi.simple.service.PaymentService;
import com.upi.simple.service.ReconciliationService;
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
    private final ReconciliationService reconciliationService;
    private final ReconciliationIssueRepository reconciliationIssueRepository;

    public AdminController(WalletService walletService, UserRepository userRepository,
                           FraudAlertRepository fraudAlertRepository, TransactionRepository transactionRepository,
                           AuditLogRepository auditLogRepository, AuditService auditService,
                           PaymentService paymentService, ReconciliationService reconciliationService,
                           ReconciliationIssueRepository reconciliationIssueRepository) {
        this.walletService = walletService;
        this.userRepository = userRepository;
        this.fraudAlertRepository = fraudAlertRepository;
        this.transactionRepository = transactionRepository;
        this.auditLogRepository = auditLogRepository;
        this.auditService = auditService;
        this.paymentService = paymentService;
        this.reconciliationService = reconciliationService;
        this.reconciliationIssueRepository = reconciliationIssueRepository;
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
        Page<Transaction> results;
        if (status == null || status.isBlank()) {
            results = transactionRepository.findAllByOrderByCreatedAtDesc(pageable);
        } else {
            com.upi.simple.state.TransactionState parsedStatus;
            try {
                parsedStatus = com.upi.simple.state.TransactionState.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new com.upi.simple.exception.InvalidStatusFilterException(status);
            }
            results = transactionRepository.findByStatusOrderByCreatedAtDesc(parsedStatus, pageable);
        }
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

    @PostMapping("/reconciliation/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ReconciliationSummaryResponse> runReconciliation(Authentication authentication) {
        ReconciliationService.ReconciliationSummary summary = reconciliationService.reconcileAll();
        auditService.record((UUID) authentication.getPrincipal(), "ADMIN_TRIGGER_RECONCILIATION", "SYSTEM",
                "reconciliation", "walletsChecked=" + summary.walletsChecked()
                        + " discrepanciesFound=" + summary.discrepanciesFound());
        return ResponseEntity.ok(new ReconciliationSummaryResponse(summary.walletsChecked(), summary.discrepanciesFound()));
    }

    @GetMapping("/reconciliation/issues")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<ReconciliationIssueResponse>> reconciliationIssues() {
        List<ReconciliationIssueResponse> issues = reconciliationIssueRepository.findByResolvedFalseOrderByDetectedAtDesc()
                .stream().map(this::toReconciliationResponse).toList();
        return ResponseEntity.ok(issues);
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
        return new TransactionResponse(t.getId().toString(), t.getStatus().name(), t.getAmount(),
                t.getFailureReason(), t.getCreatedAt(), t.getSettledAt());
    }

    private AuditLogResponse toAuditResponse(AuditLog log) {
        return new AuditLogResponse(log.getId().toString(),
                log.getActorId() == null ? null : log.getActorId().toString(),
                log.getAction(), log.getEntityType(), log.getEntityId(), log.getMetadata(), log.getOccurredAt());
    }

    private ReconciliationIssueResponse toReconciliationResponse(ReconciliationIssue issue) {
        return new ReconciliationIssueResponse(issue.getId().toString(), issue.getWalletId().toString(),
                issue.getExpectedBalance(), issue.getActualBalance(), issue.getDiscrepancy(),
                issue.isResolved(), issue.getDetectedAt());
    }
}
