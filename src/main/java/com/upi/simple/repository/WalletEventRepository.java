package com.upi.simple.repository;

import com.upi.simple.entity.WalletEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface WalletEventRepository extends JpaRepository<WalletEvent, UUID> {
    List<WalletEvent> findByWalletIdOrderByOccurredAtDesc(UUID walletId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM WalletEvent e " +
           "WHERE e.walletId = :walletId AND e.eventType = :eventType")
    BigDecimal sumByWalletIdAndEventType(@Param("walletId") UUID walletId, @Param("eventType") String eventType);
}
