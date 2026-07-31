package com.upi.simple.repository;

import com.upi.simple.entity.UpiId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UpiIdRepository extends JpaRepository<UpiId, UUID> {
    Optional<UpiId> findByVpa(String vpa);
    Optional<UpiId> findFirstByUserIdAndActiveTrue(UUID userId);
    boolean existsByVpa(String vpa);
}
