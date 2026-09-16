package com.upi.simple.service;

import com.upi.simple.entity.FraudAlert;
import com.upi.simple.entity.Wallet;
import com.upi.simple.repository.FraudAlertRepository;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.state.TransactionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class FraudDetectionService {

    private static final Logger log = LoggerFactory.getLogger(FraudDetectionService.class);

    private static final int VELOCITY_WINDOW_SECONDS = 60;
    private static final int VELOCITY_THRESHOLD_COUNT = 5;
    private static final BigDecimal LARGE_AMOUNT_RATIO = new BigDecimal("0.80");
    private static final int VELOCITY_SCORE = 50;
    private static final int LARGE_AMOUNT_SCORE = 30;
    private static final int BLOCK_THRESHOLD = 50;

    private static final int FAILED_ATTEMPTS_WINDOW_SECONDS = 300;
    private static final int FAILED_ATTEMPTS_THRESHOLD_COUNT = 3;
    private static final int FAILED_ATTEMPTS_SCORE = 40;

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public FraudDetectionService(TransactionRepository transactionRepository, WalletRepository walletRepository,
                                 FraudAlertRepository fraudAlertRepository, NotificationService notificationService,
                                 AuditService auditService) {
        this.transactionRepository = transactionRepository;
        this.walletRepository = walletRepository;
        this.fraudAlertRepository = fraudAlertRepository;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    public record RiskAssessment(int score, List<String> triggeredRules, boolean blocked) {}

    public RiskAssessment evaluate(UUID senderWalletId, BigDecimal amount, BigDecimal dailyLimit) {
        int score = 0;
        List<String> rules = new ArrayList<>();

        Instant since = Instant.now().minusSeconds(VELOCITY_WINDOW_SECONDS);
        long recentCount = transactionRepository.countBySenderWalletIdAndCreatedAtAfter(senderWalletId, since);
        if (recentCount >= VELOCITY_THRESHOLD_COUNT) {
            score += VELOCITY_SCORE;
            rules.add("RAPID_TRANSACTIONS");
        }

        if (dailyLimit != null && dailyLimit.signum() > 0
                && amount.compareTo(dailyLimit.multiply(LARGE_AMOUNT_RATIO)) >= 0) {
            score += LARGE_AMOUNT_SCORE;
            rules.add("LARGE_AMOUNT");
        }

        Instant failedSince = Instant.now().minusSeconds(FAILED_ATTEMPTS_WINDOW_SECONDS);
        long recentFailedCount = transactionRepository.countBySenderWalletIdAndStatusAndCreatedAtAfter(
                senderWalletId, TransactionState.FAILED, failedSince);
        if (recentFailedCount >= FAILED_ATTEMPTS_THRESHOLD_COUNT) {
            score += FAILED_ATTEMPTS_SCORE;
            rules.add("TOO_MANY_FAILED_ATTEMPTS");
        }

        boolean blocked = score >= BLOCK_THRESHOLD;
        if (!rules.isEmpty()) {
            log.info("Fraud check on wallet {}: score={} rules={}", senderWalletId, score, rules);
        }
        return new RiskAssessment(score, rules, blocked);
    }

    @Transactional
    public void recordAlertAndFreeze(UUID walletId, RiskAssessment risk) {
        FraudAlert alert = new FraudAlert();
        alert.setWalletId(walletId);
        alert.setRuleTriggered(String.join(",", risk.triggeredRules()));
        alert.setRiskScore(risk.score());
        fraudAlertRepository.save(alert);

        Wallet wallet = walletRepository.findById(walletId).orElseThrow();
        wallet.freeze();
        walletRepository.save(wallet);

        log.warn("Wallet {} auto-frozen due to fraud risk score {} (rules: {})",
                walletId, risk.score(), risk.triggeredRules());
        notificationService.notifyWalletFrozen(walletId.toString(), true);
        auditService.record(null, "FRAUD_AUTO_FREEZE", "WALLET", walletId.toString(),
                "score=" + risk.score() + " rules=" + String.join(",", risk.triggeredRules()));
    }
}
