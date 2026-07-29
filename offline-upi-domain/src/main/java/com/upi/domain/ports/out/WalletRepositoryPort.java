package com.upi.domain.ports.out;

import com.upi.domain.wallet.Wallet;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepositoryPort {
    Wallet save(Wallet wallet);
    Optional<Wallet> findById(UUID id);
    Optional<Wallet> findByUserId(UUID userId);
}
