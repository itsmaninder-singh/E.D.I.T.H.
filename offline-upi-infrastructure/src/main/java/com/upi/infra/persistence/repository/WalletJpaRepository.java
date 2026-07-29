package com.upi.infra.persistence.repository;

import com.upi.infra.persistence.entity.WalletJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletJpaRepository extends JpaRepository<WalletJpaEntity, UUID> {
    Optional<WalletJpaEntity> findByUserId(UUID userId);
}
