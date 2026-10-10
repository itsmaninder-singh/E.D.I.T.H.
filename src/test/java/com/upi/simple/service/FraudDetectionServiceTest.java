package com.upi.simple.service;

import com.upi.simple.repository.FraudAlertRepository;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.state.TransactionState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FraudDetectionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private FraudAlertRepository fraudAlertRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private AuditService auditService;

    private FraudDetectionService fraudDetectionService;

    @BeforeEach
    void setUp() {
        fraudDetectionService = new FraudDetectionService(
                transactionRepository, walletRepository, fraudAlertRepository,
                notificationService, auditService);
    }

    @Test
    void testNormalPaymentPassesCleanly() {
        UUID walletId = UUID.randomUUID();
        when(transactionRepository.countBySenderWalletIdAndCreatedAtAfter(eq(walletId), any(Instant.class)))
                .thenReturn(1L);
        when(transactionRepository.countBySenderWalletIdAndStatusAndCreatedAtAfter(
                eq(walletId), eq(TransactionState.FAILED), any(Instant.class))).thenReturn(0L);

        FraudDetectionService.RiskAssessment assessment = fraudDetectionService.evaluate(
                walletId, new BigDecimal("100.00"), new BigDecimal("2000.00"));

        assertFalse(assessment.blocked());
        assertEquals(0, assessment.score());
        assertTrue(assessment.triggeredRules().isEmpty());
    }

    @Test
    void testRapidTransactionsTriggersBlock() {
        UUID walletId = UUID.randomUUID();
        when(transactionRepository.countBySenderWalletIdAndCreatedAtAfter(eq(walletId), any(Instant.class)))
                .thenReturn(6L);
        when(transactionRepository.countBySenderWalletIdAndStatusAndCreatedAtAfter(
                eq(walletId), eq(TransactionState.FAILED), any(Instant.class))).thenReturn(0L);

        FraudDetectionService.RiskAssessment assessment = fraudDetectionService.evaluate(
                walletId, new BigDecimal("100.00"), new BigDecimal("2000.00"));

        assertTrue(assessment.blocked());
        assertTrue(assessment.triggeredRules().contains("RAPID_TRANSACTIONS"));
        assertTrue(assessment.score() >= 50);
    }

    @Test
    void testLargeAmountCombinedWithFailedAttemptsTriggersBlock() {
        UUID walletId = UUID.randomUUID();
        when(transactionRepository.countBySenderWalletIdAndCreatedAtAfter(eq(walletId), any(Instant.class)))
                .thenReturn(1L);
        when(transactionRepository.countBySenderWalletIdAndStatusAndCreatedAtAfter(
                eq(walletId), eq(TransactionState.FAILED), any(Instant.class))).thenReturn(4L);

        // 80% of 2000 is 1600. Here amount is 1800, which triggers LARGE_AMOUNT (30 score)
        // Failed attempts triggers TOO_MANY_FAILED_ATTEMPTS (40 score)
        // Total score = 70 >= 50 -> blocked!
        FraudDetectionService.RiskAssessment assessment = fraudDetectionService.evaluate(
                walletId, new BigDecimal("1800.00"), new BigDecimal("2000.00"));

        assertTrue(assessment.blocked());
        assertEquals(70, assessment.score());
        assertTrue(assessment.triggeredRules().contains("LARGE_AMOUNT"));
        assertTrue(assessment.triggeredRules().contains("TOO_MANY_FAILED_ATTEMPTS"));
    }
}
