package com.upi.application.wallet;

import com.upi.domain.exception.DomainException;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.wallet.Wallet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepositoryPort walletRepository;

    public WalletService(WalletRepositoryPort walletRepository) {
        this.walletRepository = walletRepository;
    }

    public Wallet getByUserId(UUID userId) {
        return walletRepository.findByUserId(userId)
                .orElseThrow(() -> new WalletNotFoundException(userId));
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

    public static class WalletNotFoundException extends DomainException {
        public WalletNotFoundException(UUID userId) {
            super("No wallet found for user: " + userId);
        }
    }
}
