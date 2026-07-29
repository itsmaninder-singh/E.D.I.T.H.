package com.upi.domain.ports.out;

import com.upi.domain.upi.UpiId;

import java.util.Optional;
import java.util.UUID;

public interface UpiIdRepositoryPort {
    UpiId save(UpiId upiId);
    Optional<UpiId> findByVpa(String vpa);
    Optional<UpiId> findFirstActiveByUserId(UUID userId);
    boolean existsByVpa(String vpa);
}
