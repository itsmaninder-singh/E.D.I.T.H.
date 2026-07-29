package com.upi.infra.persistence.repository;

import com.upi.infra.persistence.entity.UpiIdJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UpiIdJpaRepository extends JpaRepository<UpiIdJpaEntity, UUID> {
    Optional<UpiIdJpaEntity> findByVpa(String vpa);
    Optional<UpiIdJpaEntity> findFirstByUserIdAndActiveTrue(UUID userId);
    boolean existsByVpa(String vpa);
}
