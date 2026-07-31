package com.upi.simple.service;

import com.upi.simple.entity.Wallet;
import com.upi.simple.exception.WalletNotFoundException;
import com.upi.simple.repository.WalletRepository;
import org.springframework.stereotype.Service;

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
}
