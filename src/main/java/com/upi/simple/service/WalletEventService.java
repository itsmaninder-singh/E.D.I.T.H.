package com.upi.simple.service;

import com.upi.simple.entity.WalletEvent;
import com.upi.simple.repository.WalletEventRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class WalletEventService {

    private final WalletEventRepository walletEventRepository;

    public WalletEventService(WalletEventRepository walletEventRepository) {
        this.walletEventRepository = walletEventRepository;
    }

    public void recordCredit(UUID walletId, BigDecimal amount, BigDecimal balanceAfter, UUID transactionId) {
        record(walletId, "CREDIT", amount, balanceAfter, transactionId);
    }

    public void recordDebit(UUID walletId, BigDecimal amount, BigDecimal balanceAfter, UUID transactionId) {
        record(walletId, "DEBIT", amount, balanceAfter, transactionId);
    }

    private void record(UUID walletId, String eventType, BigDecimal amount, BigDecimal balanceAfter, UUID transactionId) {
        WalletEvent event = new WalletEvent();
        event.setWalletId(walletId);
        event.setEventType(eventType);
        event.setAmount(amount);
        event.setBalanceAfter(balanceAfter);
        event.setTransactionId(transactionId);
        walletEventRepository.save(event);
    }

    public List<WalletEvent> history(UUID walletId) {
        return walletEventRepository.findByWalletIdOrderByOccurredAtDesc(walletId);
    }

    public BigDecimal deriveBalance(BigDecimal openingBalance, UUID walletId) {
        BigDecimal credits = walletEventRepository.sumByWalletIdAndEventType(walletId, "CREDIT");
        BigDecimal debits = walletEventRepository.sumByWalletIdAndEventType(walletId, "DEBIT");
        return openingBalance.add(credits).subtract(debits);
    }
}
