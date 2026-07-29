package com.upi.infra.persistence.adapter;

import com.upi.domain.common.Money;
import com.upi.domain.ports.out.WalletRepositoryPort;
import com.upi.domain.wallet.Wallet;
import com.upi.domain.wallet.WalletStatus;
import com.upi.infra.persistence.entity.WalletJpaEntity;
import com.upi.infra.persistence.repository.WalletJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class WalletRepositoryAdapter implements WalletRepositoryPort {

    private final WalletJpaRepository jpaRepository;

    public WalletRepositoryAdapter(WalletJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Wallet save(Wallet wallet) {
        WalletJpaEntity entity = new WalletJpaEntity(
                wallet.getId(), wallet.getUserId(),
                wallet.getBalance().asBigDecimal(), wallet.getDailyLimit().asBigDecimal(),
                wallet.getSpentToday().asBigDecimal(), wallet.getSpentTodayDate(),
                wallet.getStatus().name(), wallet.getCreatedAt(),
                wallet.getVersion() == 0 ? null : wallet.getVersion());
        WalletJpaEntity saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Wallet> findById(UUID id) {
        return jpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Wallet> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).map(this::toDomain);
    }

    private Wallet toDomain(WalletJpaEntity e) {
        return Wallet.reconstitute(
                e.getId(), e.getUserId(),
                Money.of(e.getBalance()), Money.of(e.getDailyLimit()),
                Money.of(e.getSpentToday()), e.getSpentTodayDate(),
                WalletStatus.valueOf(e.getStatus()), e.getCreatedAt(),
                e.getVersion() == null ? 0L : e.getVersion());
    }
}
