package com.upi.simple.repository;

import com.upi.simple.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
    long countBySenderWalletIdAndCreatedAtAfter(UUID senderWalletId, Instant since);
}
