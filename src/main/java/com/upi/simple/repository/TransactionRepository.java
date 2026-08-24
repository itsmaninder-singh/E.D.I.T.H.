package com.upi.simple.repository;

import com.upi.simple.entity.Transaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
    long countBySenderWalletIdAndCreatedAtAfter(UUID senderWalletId, Instant since);
    Page<Transaction> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);
    Page<Transaction> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT t FROM Transaction t WHERE t.senderWalletId = :walletId OR t.receiverWalletId = :walletId " +
           "ORDER BY t.createdAt DESC")
    List<Transaction> findAllForWallet(@Param("walletId") UUID walletId);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.receiverWalletId = :walletId AND t.status = :status")
    BigDecimal sumCreditsForWallet(@Param("walletId") UUID walletId, @Param("status") String status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t " +
           "WHERE t.senderWalletId = :walletId AND t.status = :status")
    BigDecimal sumDebitsForWallet(@Param("walletId") UUID walletId, @Param("status") String status);

    @Query("SELECT COUNT(t) FROM Transaction t WHERE t.status = :status")
    long countByStatus(@Param("status") String status);

    @Query("SELECT COALESCE(AVG(t.amount), 0) FROM Transaction t WHERE t.status = 'COMPLETED'")
    BigDecimal averageCompletedAmount();

    @Query(value = "SELECT DATE(created_at) AS day, COUNT(*) AS cnt, COALESCE(SUM(amount), 0) AS total " +
                   "FROM transactions WHERE status = 'COMPLETED' AND created_at >= :since " +
                   "GROUP BY DATE(created_at) ORDER BY day DESC", nativeQuery = true)
    List<Object[]> dailyVolumeRaw(@Param("since") Instant since);

    @Query(value = "SELECT EXTRACT(HOUR FROM created_at) AS hr, COUNT(*) AS cnt " +
                   "FROM transactions WHERE status = 'COMPLETED' " +
                   "GROUP BY EXTRACT(HOUR FROM created_at) ORDER BY cnt DESC LIMIT 1", nativeQuery = true)
    List<Object[]> peakHourRaw();

    @Query(value = "SELECT w.user_id, u.email, SUM(t.amount) AS total " +
                   "FROM transactions t " +
                   "JOIN wallets w ON t.sender_wallet_id = w.id " +
                   "JOIN users u ON w.user_id = u.id " +
                   "WHERE t.status = 'COMPLETED' " +
                   "GROUP BY w.user_id, u.email ORDER BY total DESC LIMIT :limit", nativeQuery = true)
    List<Object[]> topSendersRaw(@Param("limit") int limit);
}
