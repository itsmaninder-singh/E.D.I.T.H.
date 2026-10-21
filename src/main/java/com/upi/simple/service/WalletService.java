package com.upi.simple.service;

import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.WalletNotFoundException;
import com.upi.simple.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private final NotificationService notificationService;

    public WalletService(WalletRepository walletRepository, NotificationService notificationService) {
        this.walletRepository = walletRepository;
        this.notificationService = notificationService;
    }

    public Wallet getByUserId(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId.toString()));
    }

    @Transactional
    public Wallet freeze(UUID userId) {
        Wallet wallet = getByUserId(userId);
        wallet.freeze();
        Wallet saved = walletRepository.save(wallet);
        notificationService.notifyWalletFrozen(saved.getId().toString(), true);
        return saved;
    }

    @Transactional
    public Wallet unfreeze(UUID userId) {
        Wallet wallet = getByUserId(userId);
        wallet.unfreeze();
        Wallet saved = walletRepository.save(wallet);
        notificationService.notifyWalletFrozen(saved.getId().toString(), false);
        return saved;
    }

    @Transactional
    public Wallet replenishOfflineQuota(UUID userId, BigDecimal amount) {
        Wallet wallet = getByUserId(userId);
        if (amount != null && amount.signum() > 0) {
            wallet.replenishOfflineQuota(amount);
        } else {
            wallet.resetOfflineSpent();
        }
        Wallet saved = walletRepository.save(wallet);
        notificationService.notifyBalanceUpdated(saved);
        return saved;
    }
}
