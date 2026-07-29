package com.upi.domain.ports.out;

import com.upi.domain.transaction.Transaction;

import java.util.Optional;
import java.util.UUID;

public interface TransactionRepositoryPort {
    Transaction save(Transaction transaction);
    Optional<Transaction> findById(UUID id);
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);
}
