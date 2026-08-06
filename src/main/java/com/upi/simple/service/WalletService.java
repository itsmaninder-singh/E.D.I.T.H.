package com.upi.simple.service;

import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.WalletNotFoundException;
import com.upi.simple.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public Wallet getByUserId(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId.toString()));
    }

    @Transactional
    public Wallet freeze(UUID userId) {
        Wallet wallet = getByUserId(userId);
        wallet.freeze();
        return walletRepository.save(wallet);
    }

    @Transactional
    public Wallet unfreeze(UUID userId) {
        Wallet wallet = getByUserId(userId);
        wallet.unfreeze();
        return walletRepository.save(wallet);
    }
}
