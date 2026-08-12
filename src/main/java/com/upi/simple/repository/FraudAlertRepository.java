package com.upi.simple.repository;

import com.upi.simple.entity.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, UUID> {
    List<FraudAlert> findAllByOrderByCreatedAtDesc();
    List<FraudAlert> findByWalletIdOrderByCreatedAtDesc(UUID walletId);
}
