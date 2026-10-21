package com.upi.simple.service;

import com.upi.simple.entity.ReconciliationIssue;
import com.upi.simple.entity.Wallet;
import com.upi.simple.repository.ReconciliationIssueRepository;
import com.upi.simple.repository.TransactionRepository;
import com.upi.simple.repository.WalletRepository;
import com.upi.simple.state.TransactionState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class ReconciliationService {

    private static final Logger log = LoggerFactory.getLogger(ReconciliationService.class);

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final ReconciliationIssueRepository reconciliationIssueRepository;
    private final AuditService auditService;

    public ReconciliationService(WalletRepository walletRepository, TransactionRepository transactionRepository,
                                 ReconciliationIssueRepository reconciliationIssueRepository,
                                 AuditService auditService) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.reconciliationIssueRepository = reconciliationIssueRepository;
        this.auditService = auditService;
    }

    public record ReconciliationSummary(int walletsChecked, int discrepanciesFound) {}

    public ReconciliationSummary reconcileAll() {
        List<Wallet> wallets = walletRepository.findAll();
        int discrepancies = 0;

        for (Wallet wallet : wallets) {
            if (reconcileWallet(wallet)) {
                discrepancies++;
            }
        }

        log.info("Reconciliation run complete: {} wallets checked, {} discrepancies found",
                wallets.size(), discrepancies);
        return new ReconciliationSummary(wallets.size(), discrepancies);
    }

    private boolean reconcileWallet(Wallet wallet) {
        BigDecimal credits = transactionRepository.sumCreditsForWallet(wallet.getId(), TransactionState.SUCCESS);
        BigDecimal debits = transactionRepository.sumDebitsForWallet(wallet.getId(), TransactionState.SUCCESS);
        BigDecimal expected = wallet.getOpeningBalance().add(credits).subtract(debits);

        if (expected.compareTo(wallet.getBalance()) != 0) {
            BigDecimal discrepancy = wallet.getBalance().subtract(expected);

            ReconciliationIssue issue = new ReconciliationIssue();
            issue.setWalletId(wallet.getId());
            issue.setExpectedBalance(expected);
            issue.setActualBalance(wallet.getBalance());
            issue.setDiscrepancy(discrepancy);
            reconciliationIssueRepository.save(issue);

            log.warn("RECONCILIATION MISMATCH: wallet {} expected={} actual={} diff={}",
                    wallet.getId(), expected, wallet.getBalance(), discrepancy);
            auditService.record(null, "RECONCILIATION_MISMATCH", "WALLET", wallet.getId().toString(),
                    "expected=" + expected + " actual=" + wallet.getBalance());
            return true;
        }

        if (wallet.getOfflineSpent() != null && wallet.getOfflineSpent().signum() > 0) {
            wallet.resetOfflineSpent();
            walletRepository.save(wallet);
            log.info("Reconciliation refreshed offline spent quota for wallet {}", wallet.getId());
        }
        return false;
    }
}
